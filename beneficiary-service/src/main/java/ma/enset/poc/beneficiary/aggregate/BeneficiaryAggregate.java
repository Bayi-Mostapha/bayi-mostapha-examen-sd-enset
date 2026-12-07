package ma.enset.poc.beneficiary.aggregate;

import ma.enset.poc.beneficiary.PersonType;
import ma.enset.poc.beneficiary.command.CreateBeneficiaryCommand;
import ma.enset.poc.beneficiary.command.DeleteBeneficiaryCommand;
import ma.enset.poc.beneficiary.command.UpdateBeneficiaryCommand;
import ma.enset.poc.beneficiary.event.BeneficiaryCreatedEvent;
import ma.enset.poc.beneficiary.event.BeneficiaryDeletedEvent;
import ma.enset.poc.beneficiary.event.BeneficiaryUpdatedEvent;
import ma.enset.poc.beneficiary.exception.BadRequestException;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class BeneficiaryAggregate {
    @AggregateIdentifier
    private String id;
    private String firstName;
    private String lastName;
    private String rib;
    private PersonType personType;
    private boolean deleted;

    public BeneficiaryAggregate() {
    }

    private boolean remoteRibCheck(String rib) {
        if (rib == null) return false;
        return rib.matches("\\d{24}") && !rib.matches("0{24}");
    }

    @CommandHandler
    public BeneficiaryAggregate(CreateBeneficiaryCommand cmd) {
        if (cmd.getFirstName() == null || cmd.getFirstName().isBlank()
                || cmd.getLastName() == null || cmd.getLastName().isBlank()
                || cmd.getRib() == null || cmd.getRib().isBlank()
                || cmd.getPersonType() == null) {
            throw new BadRequestException("All fields are required and non-blank");
        }
        if (!remoteRibCheck(cmd.getRib())) {
            throw new BadRequestException("Invalid RIB");
        }
        apply(new BeneficiaryCreatedEvent(cmd.getId(), cmd.getFirstName(), cmd.getLastName(), cmd.getRib(), cmd.getPersonType()));
    }

    @CommandHandler
    public void handle(UpdateBeneficiaryCommand cmd) {
        if (deleted) {
            throw new BadRequestException("Beneficiary is deleted");
        }
        if (cmd.getFirstName() == null || cmd.getFirstName().isBlank()
                || cmd.getLastName() == null || cmd.getLastName().isBlank()
                || cmd.getRib() == null || cmd.getRib().isBlank()
                || cmd.getPersonType() == null) {
            throw new BadRequestException("All fields are required and non-blank");
        }
        if (!remoteRibCheck(cmd.getRib())) {
            throw new BadRequestException("Invalid RIB");
        }
        apply(new BeneficiaryUpdatedEvent(cmd.getId(), cmd.getFirstName(), cmd.getLastName(), cmd.getRib(), cmd.getPersonType()));
    }

    @CommandHandler
    public void handle(DeleteBeneficiaryCommand cmd) {
        if (deleted) {
            throw new BadRequestException("Beneficiary is already deleted");
        }
        apply(new BeneficiaryDeletedEvent(cmd.getId()));
    }

    @EventSourcingHandler
    public void on(BeneficiaryCreatedEvent event) {
        this.id = event.getId();
        this.firstName = event.getFirstName();
        this.lastName = event.getLastName();
        this.rib = event.getRib();
        this.personType = event.getPersonType();
        this.deleted = false;
    }

    @EventSourcingHandler
    public void on(BeneficiaryUpdatedEvent event) {
        this.firstName = event.getFirstName();
        this.lastName = event.getLastName();
        this.rib = event.getRib();
        this.personType = event.getPersonType();
    }

    @EventSourcingHandler
    public void on(BeneficiaryDeletedEvent event) {
        this.deleted = true;
    }
}