package ma.enset.poc.transfer.aggregate;

import ma.enset.poc.transfer.TransferStatus;
import ma.enset.poc.transfer.TransferType;
import ma.enset.poc.transfer.command.CancelTransferCommand;
import ma.enset.poc.transfer.command.CreateTransferCommand;
import ma.enset.poc.transfer.command.ExecuteTransferCommand;
import ma.enset.poc.transfer.command.RejectTransferCommand;
import ma.enset.poc.transfer.event.TransferCanceledEvent;
import ma.enset.poc.transfer.event.TransferCreatedEvent;
import ma.enset.poc.transfer.event.TransferExecutedEvent;
import ma.enset.poc.transfer.event.TransferRejectedEvent;
import ma.enset.poc.transfer.exception.BadRequestException;
import ma.enset.poc.transfer.exception.ConflictException;
import ma.enset.poc.transfer.exception.InsufficientBalanceException;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigDecimal;
import java.time.Instant;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class TransferAggregate {
    @AggregateIdentifier
    private String id;
    private TransferStatus status;

    public TransferAggregate() {
    }

    private BigDecimal fetchBalance(String sourceRib) {
        if (sourceRib != null && sourceRib.endsWith("0")) {
            return new BigDecimal("500.00");
        }
        return new BigDecimal("100000.00");
    }

    @CommandHandler
    public TransferAggregate(CreateTransferCommand cmd) {
        if (cmd.getBeneficiaryId() == null || cmd.getBeneficiaryId().isBlank()) {
            throw new BadRequestException("beneficiaryId is required");
        }
        if (cmd.getType() == null) {
            throw new BadRequestException("type is required");
        }
        if (cmd.getSourceRib() == null || !cmd.getSourceRib().matches("\\d{24}")) {
            throw new BadRequestException("sourceRib must be 24 digits");
        }
        if (cmd.getAmount() == null || cmd.getAmount().compareTo(new BigDecimal("100")) <= 0) {
            throw new BadRequestException("Amount must be strictly greater than 100 DH");
        }
        BigDecimal balance = fetchBalance(cmd.getSourceRib());
        if (cmd.getAmount().compareTo(balance) > 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }
        Instant now = Instant.now();
        apply(new TransferCreatedEvent(cmd.getId(), cmd.getBeneficiaryId(), cmd.getSourceRib(),
                cmd.getAmount(), cmd.getDescription(), now, cmd.getType()));
    }

    @CommandHandler
    public void handle(ExecuteTransferCommand cmd) {
        if (status != TransferStatus.PENDING) {
            throw new ConflictException("Illegal transition " + status + " -> EXECUTED");
        }
        apply(new TransferExecutedEvent(cmd.getId()));
    }

    @CommandHandler
    public void handle(RejectTransferCommand cmd) {
        if (status != TransferStatus.PENDING) {
            throw new ConflictException("Illegal transition " + status + " -> REJECTED");
        }
        apply(new TransferRejectedEvent(cmd.getId(), cmd.getReason()));
    }

    @CommandHandler
    public void handle(CancelTransferCommand cmd) {
        if (status != TransferStatus.PENDING) {
            throw new ConflictException("Illegal transition " + status + " -> CANCELED");
        }
        apply(new TransferCanceledEvent(cmd.getId()));
    }

    @EventSourcingHandler
    public void on(TransferCreatedEvent event) {
        this.id = event.getId();
        this.status = TransferStatus.PENDING;
    }

    @EventSourcingHandler
    public void on(TransferExecutedEvent event) {
        this.status = TransferStatus.EXECUTED;
    }

    @EventSourcingHandler
    public void on(TransferRejectedEvent event) {
        this.status = TransferStatus.REJECTED;
    }

    @EventSourcingHandler
    public void on(TransferCanceledEvent event) {
        this.status = TransferStatus.CANCELED;
    }
}