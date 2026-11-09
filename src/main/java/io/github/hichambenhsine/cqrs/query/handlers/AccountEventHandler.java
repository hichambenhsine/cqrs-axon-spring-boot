package io.github.hichambenhsine.cqrs.query.handlers;

import io.github.hichambenhsine.cqrs.command.events.AccountActivatedEvent;
import io.github.hichambenhsine.cqrs.command.events.AccountCreatedEvent;
import io.github.hichambenhsine.cqrs.command.events.AccountCreditedEvent;
import io.github.hichambenhsine.cqrs.command.events.AccountDebitedEvent;
import io.github.hichambenhsine.cqrs.command.events.AccountStatusUpdatedEvent;
import io.github.hichambenhsine.cqrs.enums.OperationType;
import io.github.hichambenhsine.cqrs.query.entities.Account;
import io.github.hichambenhsine.cqrs.query.entities.AccountOperation;
import io.github.hichambenhsine.cqrs.query.queries.WatchEventQuery;
import io.github.hichambenhsine.cqrs.query.repositories.AccountOperationRepository;
import io.github.hichambenhsine.cqrs.query.repositories.AccountRepository;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.EventMessage;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional
@ProcessingGroup("account-projection")
public class AccountEventHandler {

    private final AccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;
    private final QueryUpdateEmitter queryUpdateEmitter;

    public AccountEventHandler(AccountRepository accountRepository,
                               AccountOperationRepository operationRepository,
                               QueryUpdateEmitter queryUpdateEmitter) {
        this.accountRepository = accountRepository;
        this.operationRepository = operationRepository;
        this.queryUpdateEmitter = queryUpdateEmitter;
    }

    @EventHandler
    public void on(AccountCreatedEvent event, EventMessage<AccountCreatedEvent> eventMessage) {
        Account account = Account.builder()
                .id(event.id())
                .balance(event.initialBalance())
                .currency(event.currency())
                .status(event.status())
                .createdAt(eventMessage.getTimestamp())
                .build();
        accountRepository.save(account);
    }

    @EventHandler
    public void on(AccountActivatedEvent event) {
        Account account = accountRepository.findById(event.id())
                .orElseThrow(() -> new IllegalStateException("Account not found for activation: " + event.id()));
        account.setStatus(event.status());
        accountRepository.save(account);
    }

    @EventHandler
    public void on(AccountCreditedEvent event, EventMessage<AccountCreditedEvent> eventMessage) {
        Account account = accountRepository.findById(event.id())
                .orElseThrow(() -> new IllegalStateException("Account not found for credit: " + event.id()));
        account.setBalance(account.getBalance() + event.amount());
        accountRepository.save(account);

        AccountOperation operation = operationRepository.save(AccountOperation.builder()
                .account(account)
                .amount(event.amount())
                .currency(event.currency())
                .type(OperationType.CREDIT)
                .date(eventMessage.getTimestamp())
                .build());

        queryUpdateEmitter.emit(WatchEventQuery.class,
                query -> event.id().equals(query.accountId()),
                operation);
    }

    @EventHandler
    public void on(AccountDebitedEvent event, EventMessage<AccountDebitedEvent> eventMessage) {
        Account account = accountRepository.findById(event.id())
                .orElseThrow(() -> new IllegalStateException("Account not found for debit: " + event.id()));
        account.setBalance(account.getBalance() - event.amount());
        accountRepository.save(account);

        AccountOperation operation = operationRepository.save(AccountOperation.builder()
                .account(account)
                .amount(event.amount())
                .currency(event.currency())
                .type(OperationType.DEBIT)
                .date(eventMessage.getTimestamp())
                .build());

        queryUpdateEmitter.emit(WatchEventQuery.class,
                query -> event.id().equals(query.accountId()),
                operation);
    }

    @EventHandler
    public void on(AccountStatusUpdatedEvent event) {
        Account account = accountRepository.findById(event.id())
                .orElseThrow(() -> new IllegalStateException("Account not found for status update: " + event.id()));
        account.setStatus(event.status());
        accountRepository.save(account);
    }
}
