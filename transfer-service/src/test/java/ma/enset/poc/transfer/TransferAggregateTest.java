package ma.enset.poc.transfer;

import ma.enset.poc.transfer.aggregate.TransferAggregate;
import ma.enset.poc.transfer.command.CancelTransferCommand;
import ma.enset.poc.transfer.command.CreateTransferCommand;
import ma.enset.poc.transfer.command.ExecuteTransferCommand;
import ma.enset.poc.transfer.command.RejectTransferCommand;
import ma.enset.poc.transfer.event.TransferCanceledEvent;
import ma.enset.poc.transfer.event.TransferCreatedEvent;
import ma.enset.poc.transfer.event.TransferExecutedEvent;
import ma.enset.poc.transfer.event.TransferRejectedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

class TransferAggregateTest {
    private AggregateTestFixture<TransferAggregate> fixture;

    @BeforeEach
    void setup() {
        fixture = new AggregateTestFixture<>(TransferAggregate.class);
    }

    @Test
    void createTransfer_amountTooSmall_shouldFail() {
        fixture.givenNoPriorActivity()
                .when(new CreateTransferCommand("t1", "b1", "011780000012345678901234", new BigDecimal("100"), "desc", TransferType.NORMAL))
                .expectExceptionMessage("Amount must be strictly greater than 100 DH");
    }

    @Test
    void createTransfer_amount101_ok() {
        fixture.givenNoPriorActivity()
                .when(new CreateTransferCommand("t2", "b1", "011780000012345678901234", new BigDecimal("101"), "desc", TransferType.NORMAL))
                .expectSuccessfulHandlerExecution();
    }

    @Test
    void createTransfer_insufficientBalance_ribEndsWith0_amount1000_shouldFail() {
        fixture.givenNoPriorActivity()
                .when(new CreateTransferCommand("t3", "b1", "011780000012345678901230", new BigDecimal("1000"), "desc", TransferType.NORMAL))
                .expectExceptionMessage("Insufficient balance");
    }

    @Test
    void execute_fromPending_ok() {
        fixture.given(new TransferCreatedEvent("t5", "b1", "011780000012345678901234", new BigDecimal("200"), "desc", Instant.now(), TransferType.NORMAL))
                .when(new ExecuteTransferCommand("t5"))
                .expectEvents(new TransferExecutedEvent("t5"));
    }

    @Test
    void reject_fromPending_ok() {
        fixture.given(new TransferCreatedEvent("t6", "b1", "011780000012345678901234", new BigDecimal("200"), "desc", Instant.now(), TransferType.NORMAL))
                .when(new RejectTransferCommand("t6", "fraud"))
                .expectEvents(new TransferRejectedEvent("t6", "fraud"));
    }

    @Test
    void cancel_fromPending_ok() {
        fixture.given(new TransferCreatedEvent("t7", "b1", "011780000012345678901234", new BigDecimal("200"), "desc", Instant.now(), TransferType.NORMAL))
                .when(new CancelTransferCommand("t7"))
                .expectEvents(new TransferCanceledEvent("t7"));
    }

    @Test
    void illegalTransitions_executedToCanceled() {
        fixture.given(new TransferCreatedEvent("t8", "b1", "011780000012345678901234", new BigDecimal("200"), "desc", Instant.now(), TransferType.NORMAL),
                        new TransferExecutedEvent("t8"))
                .when(new CancelTransferCommand("t8"))
                .expectException(Exception.class);
    }

    @Test
    void illegalTransitions_rejectedToExecuted() {
        fixture.given(new TransferCreatedEvent("t9", "b1", "011780000012345678901234", new BigDecimal("200"), "desc", Instant.now(), TransferType.NORMAL),
                        new TransferRejectedEvent("t9", "x"))
                .when(new ExecuteTransferCommand("t9"))
                .expectException(Exception.class);
    }

    @Test
    void illegalTransitions_canceledToReject() {
        fixture.given(new TransferCreatedEvent("t10", "b1", "011780000012345678901234", new BigDecimal("200"), "desc", Instant.now(), TransferType.NORMAL),
                        new TransferCanceledEvent("t10"))
                .when(new RejectTransferCommand("t10", "x"))
                .expectException(Exception.class);
    }
}