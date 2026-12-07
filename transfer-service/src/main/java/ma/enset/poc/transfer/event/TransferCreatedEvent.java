package ma.enset.poc.transfer.event;

import ma.enset.poc.transfer.TransferType;

import java.math.BigDecimal;
import java.time.Instant;

public class TransferCreatedEvent {
    private String id;
    private String beneficiaryId;
    private String sourceRib;
    private BigDecimal amount;
    private String description;
    private Instant date;
    private TransferType type;

    public TransferCreatedEvent() {
    }

    public TransferCreatedEvent(String id, String beneficiaryId, String sourceRib, BigDecimal amount, String description, Instant date, TransferType type) {
        this.id = id;
        this.beneficiaryId = beneficiaryId;
        this.sourceRib = sourceRib;
        this.amount = amount;
        this.description = description;
        this.date = date;
        this.type = type;
    }

    public String getId() {
        return id;
    }

    public String getBeneficiaryId() {
        return beneficiaryId;
    }

    public String getSourceRib() {
        return sourceRib;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getDescription() {
        return description;
    }

    public Instant getDate() {
        return date;
    }

    public TransferType getType() {
        return type;
    }
}