package ma.enset.poc.transfer.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public class RejectTransferCommand {
    @TargetAggregateIdentifier
    private String id;
    private String reason;

    public RejectTransferCommand(String id, String reason) {
        this.id = id;
        this.reason = reason;
    }

    public String getId() {
        return id;
    }

    public String getReason() {
        return reason;
    }
}