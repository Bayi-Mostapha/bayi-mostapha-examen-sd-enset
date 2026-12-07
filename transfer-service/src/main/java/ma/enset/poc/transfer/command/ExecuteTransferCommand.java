package ma.enset.poc.transfer.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public class ExecuteTransferCommand {
    @TargetAggregateIdentifier
    private String id;

    public ExecuteTransferCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}