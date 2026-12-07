package ma.enset.poc.beneficiary.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public class DeleteBeneficiaryCommand {
    @TargetAggregateIdentifier
    private String id;

    public DeleteBeneficiaryCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}