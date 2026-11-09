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
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
public class AccountAggregate {

    @AggregateIdentifier
    private String accountId;
    private double balance;
    private AccountStatus status;

    protected AccountAggregate() {
        // Required by Axon framework
    }

    @CommandHandler
    public AccountAggregate(AddAccountCommand command) {
        if (command.initialBalance() <= 0) {
            throw new IllegalArgumentException("Initial balance must be greater than zero");
        }
        if (command.currency() == null || command.currency().isBlank()) {
            throw new IllegalArgumentException("Currency is required");
        }
        AggregateLifecycle.apply(new AccountCreatedEvent(
                command.id(),
                command.initialBalance(),
                AccountStatus.CREATED,
                command.currency()
        ));
        AggregateLifecycle.apply(new AccountActivatedEvent(command.id(), AccountStatus.ACTIVATED));
    }

    @CommandHandler
    public void handle(CreditAccountCommand command) {
        if (status != AccountStatus.ACTIVATED) {
            throw new IllegalStateException("Account must be activated before crediting");
        }
        if (command.amount() <= 0) {
            throw new IllegalArgumentException("Credit amount must be greater than zero");
        }
        AggregateLifecycle.apply(new AccountCreditedEvent(command.id(), command.amount(), command.currency()));
    }

    @CommandHandler
    public void handle(DebitAccountCommand command) {
        if (status != AccountStatus.ACTIVATED) {
            throw new IllegalStateException("Account must be activated before debiting");
        }
        if (command.amount() <= 0) {
            throw new IllegalArgumentException("Debit amount must be greater than zero");
        }
        if (balance < command.amount()) {
            throw new IllegalStateException("Insufficient balance for debit");
        }
        AggregateLifecycle.apply(new AccountDebitedEvent(command.id(), command.amount(), command.currency()));
    }

    @CommandHandler
    public void handle(UpdateAccountStatusCommand command) {
        if (command.status() == null) {
            throw new IllegalArgumentException("Status is required");
        }
        if (status == command.status()) {
            throw new IllegalStateException("Account is already in status " + command.status());
        }
        AggregateLifecycle.apply(new AccountStatusUpdatedEvent(command.id(), command.status()));
    }

    @EventSourcingHandler
    public void on(AccountCreatedEvent event) {
        this.accountId = event.id();
        this.balance = event.initialBalance();
        this.status = event.status();
    }

    @EventSourcingHandler
    public void on(AccountActivatedEvent event) {
        this.accountId = event.id();
        this.status = event.status();
    }

    @EventSourcingHandler
    public void on(AccountCreditedEvent event) {
        this.accountId = event.id();
        this.balance += event.amount();
    }

    @EventSourcingHandler
    public void on(AccountDebitedEvent event) {
        this.accountId = event.id();
        this.balance -= event.amount();
    }

    @EventSourcingHandler
    public void on(AccountStatusUpdatedEvent event) {
        this.accountId = event.id();
        this.status = event.status();
    }
}
