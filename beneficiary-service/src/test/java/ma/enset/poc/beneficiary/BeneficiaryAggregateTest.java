package ma.enset.poc.beneficiary;

import ma.enset.poc.beneficiary.aggregate.BeneficiaryAggregate;
import ma.enset.poc.beneficiary.command.CreateBeneficiaryCommand;
import ma.enset.poc.beneficiary.command.DeleteBeneficiaryCommand;
import ma.enset.poc.beneficiary.command.UpdateBeneficiaryCommand;
import ma.enset.poc.beneficiary.event.BeneficiaryCreatedEvent;
import ma.enset.poc.beneficiary.event.BeneficiaryDeletedEvent;
import ma.enset.poc.beneficiary.event.BeneficiaryUpdatedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BeneficiaryAggregateTest {
    private AggregateTestFixture<BeneficiaryAggregate> fixture;

    @BeforeEach
    void setup() {
        fixture = new AggregateTestFixture<>(BeneficiaryAggregate.class);
    }

    @Test
    void createBeneficiary_success() {
        String id = "b1";
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand(id, "Ahmed", "Alaoui", "011780000012345678901234", PersonType.PHYSICAL))
                .expectEvents(new BeneficiaryCreatedEvent(id, "Ahmed", "Alaoui", "011780000012345678901234", PersonType.PHYSICAL));
    }

    @Test
    void createBeneficiary_invalidRib() {
        String id = "b2";
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand(id, "Ahmed", "Alaoui", "123", PersonType.PHYSICAL))
                .expectExceptionMessage("Invalid RIB");
    }

    @Test
    void deleteBeneficiary_success() {
        String id = "b3";
        fixture.given(new BeneficiaryCreatedEvent(id, "A", "B", "011780000012345678901234", PersonType.MORAL))
                .when(new DeleteBeneficiaryCommand(id))
                .expectEvents(new BeneficiaryDeletedEvent(id));
    }
}