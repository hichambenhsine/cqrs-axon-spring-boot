package io.github.hichambenhsine.cqrs.command.aggregates;

import io.github.hichambenhsine.cqrs.command.commands.AddAccountCommand;
import io.github.hichambenhsine.cqrs.command.commands.CreditAccountCommand;
import io.github.hichambenhsine.cqrs.command.commands.DebitAccountCommand;
import io.github.hichambenhsine.cqrs.command.commands.UpdateAccountStatusCommand;
import io.github.hichambenhsine.cqrs.command.events.AccountActivatedEvent;
import io.github.hichambenhsine.cqrs.command.events.AccountCreatedEvent;
import io.github.hichambenhsine.cqrs.command.events.AccountCreditedEvent;
import io.github.hichambenhsine.cqrs.command.events.AccountDebitedEvent;
import io.github.hichambenhsine.cqrs.command.events.AccountStatusUpdatedEvent;
import io.github.hichambenhsine.cqrs.enums.AccountStatus;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccountAggregateTest {

    private FixtureConfiguration<AccountAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(AccountAggregate.class);
    }

    @Test
    void createAccountWithPositiveBalanceEmitsCreatedAndActivatedEvents() {
        fixture.givenNoPriorActivity()
                .when(new AddAccountCommand("acc-1", 1000.0, "MAD", AccountStatus.CREATED))
                .expectSuccessfulHandlerExecution()
                .expectEvents(
                        new AccountCreatedEvent("acc-1", 1000.0, AccountStatus.CREATED, "MAD"),
                        new AccountActivatedEvent("acc-1", AccountStatus.ACTIVATED)
                );
    }

    @Test
    void createAccountWithNegativeOrZeroBalanceThrowsException() {
        fixture.givenNoPriorActivity()
                .when(new AddAccountCommand("acc-1", 0.0, "MAD", AccountStatus.CREATED))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void createAccountWithNegativeBalanceThrowsException() {
        fixture.givenNoPriorActivity()
                .when(new AddAccountCommand("acc-2", -10.0, "MAD", AccountStatus.CREATED))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void creditActivatedAccountEmitsCreditedEvent() {
        fixture.given(
                        new AccountCreatedEvent("acc-1", 1000.0, AccountStatus.CREATED, "MAD"),
                        new AccountActivatedEvent("acc-1", AccountStatus.ACTIVATED)
                )
                .when(new CreditAccountCommand("acc-1", 200.0, "MAD"))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new AccountCreditedEvent("acc-1", 200.0, "MAD"));
    }

    @Test
    void creditNonActivatedAccountThrowsException() {
        fixture.given(new AccountCreatedEvent("acc-1", 1000.0, AccountStatus.CREATED, "MAD"))
                .when(new CreditAccountCommand("acc-1", 200.0, "MAD"))
                .expectException(IllegalStateException.class);
    }

    @Test
    void creditNegativeAmountThrowsException() {
        fixture.given(
                        new AccountCreatedEvent("acc-2", 1000.0, AccountStatus.CREATED, "MAD"),
                        new AccountActivatedEvent("acc-2", AccountStatus.ACTIVATED)
                )
                .when(new CreditAccountCommand("acc-2", -50.0, "MAD"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void debitWithSufficientBalanceEmitsDebitedEvent() {
        fixture.given(
                        new AccountCreatedEvent("acc-1", 1000.0, AccountStatus.CREATED, "MAD"),
                        new AccountActivatedEvent("acc-1", AccountStatus.ACTIVATED)
                )
                .when(new DebitAccountCommand("acc-1", 300.0, "MAD"))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new AccountDebitedEvent("acc-1", 300.0, "MAD"));
    }

    @Test
    void debitMoreThanBalanceThrowsException() {
        fixture.given(
                        new AccountCreatedEvent("acc-1", 100.0, AccountStatus.CREATED, "MAD"),
                        new AccountActivatedEvent("acc-1", AccountStatus.ACTIVATED)
                )
                .when(new DebitAccountCommand("acc-1", 300.0, "MAD"))
                .expectException(IllegalStateException.class);
    }

    @Test
    void debitOnSuspendedAccountThrowsException() {
        fixture.given(
                        new AccountCreatedEvent("acc-2", 500.0, AccountStatus.CREATED, "MAD"),
                        new AccountActivatedEvent("acc-2", AccountStatus.ACTIVATED),
                        new AccountStatusUpdatedEvent("acc-2", AccountStatus.SUSPENDED)
                )
                .when(new DebitAccountCommand("acc-2", 50.0, "MAD"))
                .expectException(IllegalStateException.class);
    }

    @Test
    void updateStatusToDifferentStatusEmitsEvent() {
        fixture.given(
                        new AccountCreatedEvent("acc-1", 1000.0, AccountStatus.CREATED, "MAD"),
                        new AccountActivatedEvent("acc-1", AccountStatus.ACTIVATED)
                )
                .when(new UpdateAccountStatusCommand("acc-1", AccountStatus.SUSPENDED))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new AccountStatusUpdatedEvent("acc-1", AccountStatus.SUSPENDED));
    }

    @Test
    void updateStatusToSameStatusThrowsException() {
        fixture.given(
                        new AccountCreatedEvent("acc-1", 1000.0, AccountStatus.CREATED, "MAD"),
                        new AccountActivatedEvent("acc-1", AccountStatus.ACTIVATED)
                )
                .when(new UpdateAccountStatusCommand("acc-1", AccountStatus.ACTIVATED))
                .expectException(IllegalStateException.class);
    }
}
