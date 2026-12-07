package ma.enset.poc.transfer.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public class CancelTransferCommand {
    @TargetAggregateIdentifier
    private String id;

    public CancelTransferCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}