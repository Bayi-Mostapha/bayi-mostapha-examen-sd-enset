package ma.enset.poc.beneficiary.projection;

import ma.enset.poc.beneficiary.event.BeneficiaryCreatedEvent;
import ma.enset.poc.beneficiary.event.BeneficiaryDeletedEvent;
import ma.enset.poc.beneficiary.event.BeneficiaryUpdatedEvent;
import ma.enset.poc.beneficiary.exception.ConflictException;
import ma.enset.poc.beneficiary.exception.NotFoundException;
import ma.enset.poc.beneficiary.query.BeneficiaryListResponse;
import ma.enset.poc.beneficiary.query.GetAllBeneficiariesQuery;
import ma.enset.poc.beneficiary.query.GetBeneficiaryByIdQuery;
import ma.enset.poc.beneficiary.rest.BeneficiaryDto;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class BeneficiaryProjection {
    private final BeneficiaryRepository repository;

    public BeneficiaryProjection(BeneficiaryRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(BeneficiaryCreatedEvent event) {
        Optional<BeneficiaryEntity> existingByRib = repository.findByRibAndDeletedFalse(event.getRib());
        if (existingByRib.isPresent()) {
            return; // should not happen due to validation, but keep safe
        }
        BeneficiaryEntity entity = new BeneficiaryEntity();
        entity.setId(event.getId());
        entity.setFirstName(event.getFirstName());
        entity.setLastName(event.getLastName());
        entity.setRib(event.getRib());
        entity.setPersonType(event.getPersonType() != null ? event.getPersonType().name() : null);
        entity.setDeleted(false);
        repository.save(entity);
    }

    @EventHandler
    public void on(BeneficiaryUpdatedEvent event) {
        Optional<BeneficiaryEntity> opt = repository.findById(event.getId());
        if (opt.isPresent()) {
            BeneficiaryEntity entity = opt.get();
            if (entity.isDeleted()) {
                return;
            }
            entity.setFirstName(event.getFirstName());
            entity.setLastName(event.getLastName());
            entity.setRib(event.getRib());
            entity.setPersonType(event.getPersonType() != null ? event.getPersonType().name() : null);
            repository.save(entity);
        }
    }

    @EventHandler
    public void on(BeneficiaryDeletedEvent event) {
        Optional<BeneficiaryEntity> opt = repository.findById(event.getId());
        if (opt.isPresent()) {
            BeneficiaryEntity entity = opt.get();
            entity.setDeleted(true);
            repository.save(entity);
        }
    }

    @QueryHandler
    public BeneficiaryListResponse handle(GetAllBeneficiariesQuery query) {
        return new BeneficiaryListResponse(repository.findByDeletedFalse().stream()
                .map(this::toDto)
                .collect(Collectors.toList()));
    }

    @QueryHandler
    public BeneficiaryDto handle(GetBeneficiaryByIdQuery query) {
        BeneficiaryEntity entity = repository.findByIdAndDeletedFalse(query.getId())
                .orElseThrow(() -> new NotFoundException("Beneficiary not found"));
        return toDto(entity);
    }

    private BeneficiaryDto toDto(BeneficiaryEntity entity) {
        BeneficiaryDto dto = new BeneficiaryDto();
        dto.setId(entity.getId());
        dto.setFirstName(entity.getFirstName());
        dto.setLastName(entity.getLastName());
        dto.setRib(entity.getRib());
        dto.setPersonType(entity.getPersonType() != null ? ma.enset.poc.beneficiary.PersonType.valueOf(entity.getPersonType()) : null);
        return dto;
    }
}