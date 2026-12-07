package ma.enset.poc.transfer.rest;

import ma.enset.poc.transfer.command.CancelTransferCommand;
import ma.enset.poc.transfer.command.CreateTransferCommand;
import ma.enset.poc.transfer.command.ExecuteTransferCommand;
import ma.enset.poc.transfer.command.RejectTransferCommand;
import ma.enset.poc.transfer.exception.BadRequestException;
import ma.enset.poc.transfer.query.GetTransferByIdQuery;
import ma.enset.poc.transfer.query.GetTransfersQuery;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/transfers")
public class TransferRestController {
    private final CommandGateway commandGateway;
    private final QueryGateway queryGateway;

    public TransferRestController(CommandGateway commandGateway, QueryGateway queryGateway) {
        this.commandGateway = commandGateway;
        this.queryGateway = queryGateway;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> create(@RequestBody Map<String, Object> body) {
        String beneficiaryId = body.get("beneficiaryId") != null ? body.get("beneficiaryId").toString() : null;
        String sourceRib = body.get("sourceRib") != null ? body.get("sourceRib").toString() : null;
        Object amountObj = body.get("amount");
        String description = body.get("description") != null ? body.get("description").toString() : null;
        String typeStr = body.get("type") != null ? body.get("type").toString() : null;
        if (beneficiaryId == null || beneficiaryId.isBlank() || typeStr == null || typeStr.isBlank()) {
            throw new BadRequestException("beneficiaryId and type are required");
        }
        BigDecimal amount;
        try {
            amount = amountObj == null ? null : new BigDecimal(amountObj.toString());
        } catch (Exception e) {
            throw new BadRequestException("Invalid amount");
        }
        ma.enset.poc.transfer.TransferType type;
        try {
            type = ma.enset.poc.transfer.TransferType.valueOf(typeStr);
        } catch (Exception e) {
            throw new BadRequestException("Invalid type");
        }
        String id = UUID.randomUUID().toString();
        commandGateway.sendAndWait(new CreateTransferCommand(id, beneficiaryId, sourceRib, amount, description, type));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @PostMapping("/{id}/execute")
    public ResponseEntity<Map<String, String>> execute(@PathVariable String id) {
        commandGateway.sendAndWait(new ExecuteTransferCommand(id));
        return ResponseEntity.ok(Map.of("id", id));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<Map<String, String>> reject(@PathVariable String id, @RequestBody Map<String, Object> body) {
        String reason = body.get("reason") != null ? body.get("reason").toString() : null;
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("reason is required");
        }
        commandGateway.sendAndWait(new RejectTransferCommand(id, reason));
        return ResponseEntity.ok(Map.of("id", id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Map<String, String>> cancel(@PathVariable String id) {
        commandGateway.sendAndWait(new CancelTransferCommand(id));
        return ResponseEntity.ok(Map.of("id", id));
    }

    @GetMapping
    public ResponseEntity<List<TransferDto>> getAll(@RequestParam(required = false) String status,
                                                     @RequestParam(required = false) String beneficiaryId) {
        ma.enset.poc.transfer.query.TransferListResponse result = queryGateway
                .query(new GetTransfersQuery(status, beneficiaryId), ResponseTypes.instanceOf(ma.enset.poc.transfer.query.TransferListResponse.class))
                .join();
        return ResponseEntity.ok(result.getItems());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransferDto> getById(@PathVariable String id) {
        TransferDto dto = queryGateway.query(new GetTransferByIdQuery(id), TransferDto.class).join();
        return ResponseEntity.ok(dto);
    }
}