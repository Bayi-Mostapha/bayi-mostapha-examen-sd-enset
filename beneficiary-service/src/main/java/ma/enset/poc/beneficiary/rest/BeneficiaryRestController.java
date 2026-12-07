package ma.enset.poc.beneficiary.rest;

import ma.enset.poc.beneficiary.PersonType;
import ma.enset.poc.beneficiary.command.CreateBeneficiaryCommand;
import ma.enset.poc.beneficiary.command.DeleteBeneficiaryCommand;
import ma.enset.poc.beneficiary.command.UpdateBeneficiaryCommand;
import ma.enset.poc.beneficiary.exception.ConflictException;
import ma.enset.poc.beneficiary.projection.BeneficiaryEntity;
import ma.enset.poc.beneficiary.projection.BeneficiaryRepository;
import ma.enset.poc.beneficiary.query.GetAllBeneficiariesQuery;
import ma.enset.poc.beneficiary.query.GetBeneficiaryByIdQuery;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryRestController {
    private final CommandGateway commandGateway;
    private final QueryGateway queryGateway;
    private final BeneficiaryRepository repository;

    public BeneficiaryRestController(CommandGateway commandGateway, QueryGateway queryGateway, BeneficiaryRepository repository) {
        this.commandGateway = commandGateway;
        this.queryGateway = queryGateway;
        this.repository = repository;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> create(@RequestBody BeneficiaryDto body) {
        if (body.getFirstName() == null || body.getFirstName().isBlank()
                || body.getLastName() == null || body.getLastName().isBlank()
                || body.getRib() == null || body.getRib().isBlank()
                || body.getPersonType() == null) {
            throw new ma.enset.poc.beneficiary.exception.BadRequestException("All fields are required and non-blank");
        }
        Optional<BeneficiaryEntity> existing = repository.findByRibAndDeletedFalse(body.getRib());
        if (existing.isPresent()) {
            throw new ConflictException("Duplicate RIB");
        }
        String id = UUID.randomUUID().toString();
        commandGateway.sendAndWait(new CreateBeneficiaryCommand(id, body.getFirstName(), body.getLastName(), body.getRib(), body.getPersonType()));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, String>> update(@PathVariable String id, @RequestBody BeneficiaryDto body) {
        if (body.getFirstName() == null || body.getFirstName().isBlank()
                || body.getLastName() == null || body.getLastName().isBlank()
                || body.getRib() == null || body.getRib().isBlank()
                || body.getPersonType() == null) {
            throw new ma.enset.poc.beneficiary.exception.BadRequestException("All fields are required and non-blank");
        }
        Optional<BeneficiaryEntity> existing = repository.findByRibAndDeletedFalse(body.getRib());
        if (existing.isPresent() && !existing.get().getId().equals(id)) {
            throw new ConflictException("Duplicate RIB");
        }
        commandGateway.sendAndWait(new UpdateBeneficiaryCommand(id, body.getFirstName(), body.getLastName(), body.getRib(), body.getPersonType()));
        return ResponseEntity.ok(Map.of("id", id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        commandGateway.sendAndWait(new DeleteBeneficiaryCommand(id));
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<BeneficiaryDto>> getAll() {
        ma.enset.poc.beneficiary.query.BeneficiaryListResponse result = queryGateway
                .query(new GetAllBeneficiariesQuery(), ResponseTypes.instanceOf(ma.enset.poc.beneficiary.query.BeneficiaryListResponse.class))
                .join();
        return ResponseEntity.ok(result.getItems());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BeneficiaryDto> getById(@PathVariable String id) {
        BeneficiaryDto dto = queryGateway.query(new GetBeneficiaryByIdQuery(id), BeneficiaryDto.class).join();
        return ResponseEntity.ok(dto);
    }
}