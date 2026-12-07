package ma.enset.poc.beneficiary.command;

import ma.enset.poc.beneficiary.PersonType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public class CreateBeneficiaryCommand {
    @TargetAggregateIdentifier
    private String id;
    private String firstName;
    private String lastName;
    private String rib;
    private PersonType personType;

    public CreateBeneficiaryCommand(String id, String firstName, String lastName, String rib, PersonType personType) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.rib = rib;
        this.personType = personType;
    }

    public String getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getRib() {
        return rib;
    }

    public PersonType getPersonType() {
        return personType;
    }
}