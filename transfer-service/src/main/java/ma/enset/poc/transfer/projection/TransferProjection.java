package ma.enset.poc.transfer.projection;

import ma.enset.poc.transfer.TransferStatus;
import ma.enset.poc.transfer.TransferType;
import ma.enset.poc.transfer.event.TransferCanceledEvent;
import ma.enset.poc.transfer.event.TransferCreatedEvent;
import ma.enset.poc.transfer.event.TransferExecutedEvent;
import ma.enset.poc.transfer.event.TransferRejectedEvent;
import ma.enset.poc.transfer.exception.NotFoundException;
import ma.enset.poc.transfer.query.GetTransferByIdQuery;
import ma.enset.poc.transfer.query.TransferListResponse;
import ma.enset.poc.transfer.query.GetTransfersQuery;
import ma.enset.poc.transfer.rest.TransferDto;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class TransferProjection {
    private final TransferRepository repository;

    public TransferProjection(TransferRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(TransferCreatedEvent event) {
        TransferEntity entity = new TransferEntity();
        entity.setId(event.getId());
        entity.setBeneficiaryId(event.getBeneficiaryId());
        entity.setSourceRib(event.getSourceRib());
        entity.setAmount(event.getAmount());
        entity.setDescription(event.getDescription());
        entity.setDate(event.getDate());
        entity.setType(event.getType() != null ? event.getType().name() : null);
        entity.setStatus(TransferStatus.PENDING.name());
        entity.setRejectionReason(null);
        repository.save(entity);
    }

    @EventHandler
    public void on(TransferExecutedEvent event) {
        Optional<TransferEntity> opt = repository.findById(event.getId());
        if (opt.isPresent()) {
            TransferEntity e = opt.get();
            e.setStatus(TransferStatus.EXECUTED.name());
            repository.save(e);
        }
    }

    @EventHandler
    public void on(TransferRejectedEvent event) {
        Optional<TransferEntity> opt = repository.findById(event.getId());
        if (opt.isPresent()) {
            TransferEntity e = opt.get();
            e.setStatus(TransferStatus.REJECTED.name());
            e.setRejectionReason(event.getReason());
            repository.save(e);
        }
    }

    @EventHandler
    public void on(TransferCanceledEvent event) {
        Optional<TransferEntity> opt = repository.findById(event.getId());
        if (opt.isPresent()) {
            TransferEntity e = opt.get();
            e.setStatus(TransferStatus.CANCELED.name());
            repository.save(e);
        }
    }

    @QueryHandler
    public TransferListResponse handle(GetTransfersQuery query) {
        List<TransferEntity> all;
        if (query.getStatus() != null && query.getBeneficiaryId() != null) {
            all = repository.findByStatusAndBeneficiaryId(query.getStatus(), query.getBeneficiaryId());
        } else if (query.getStatus() != null) {
            all = repository.findByStatus(query.getStatus());
        } else if (query.getBeneficiaryId() != null) {
            all = repository.findByBeneficiaryId(query.getBeneficiaryId());
        } else {
            all = repository.findAll();
        }
        return new TransferListResponse(all.stream().map(this::toDto).collect(Collectors.toList()));
    }

    @QueryHandler
    public TransferDto handle(GetTransferByIdQuery query) {
        TransferEntity entity = repository.findById(query.getId())
                .orElseThrow(() -> new NotFoundException("Transfer not found"));
        return toDto(entity);
    }

    private TransferDto toDto(TransferEntity entity) {
        TransferDto dto = new TransferDto();
        dto.setId(entity.getId());
        dto.setBeneficiaryId(entity.getBeneficiaryId());
        dto.setSourceRib(entity.getSourceRib());
        dto.setAmount(entity.getAmount());
        dto.setDescription(entity.getDescription());
        dto.setDate(entity.getDate());
        dto.setType(entity.getType() != null ? TransferType.valueOf(entity.getType()) : null);
        dto.setStatus(entity.getStatus() != null ? TransferStatus.valueOf(entity.getStatus()) : null);
        dto.setRejectionReason(entity.getRejectionReason());
        return dto;
    }
}