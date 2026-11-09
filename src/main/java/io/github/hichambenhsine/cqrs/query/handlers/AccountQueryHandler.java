package io.github.hichambenhsine.cqrs.query.handlers;

import io.github.hichambenhsine.cqrs.query.dto.AccountStatementResponseDTO;
import io.github.hichambenhsine.cqrs.query.entities.Account;
import io.github.hichambenhsine.cqrs.query.entities.AccountOperation;
import io.github.hichambenhsine.cqrs.query.queries.GetAccountStatementQuery;
import io.github.hichambenhsine.cqrs.query.queries.GetAllAccountsQuery;
import io.github.hichambenhsine.cqrs.query.queries.WatchEventQuery;
import io.github.hichambenhsine.cqrs.query.repositories.AccountOperationRepository;
import io.github.hichambenhsine.cqrs.query.repositories.AccountRepository;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AccountQueryHandler {

    private final AccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;

    public AccountQueryHandler(AccountRepository accountRepository,
                               AccountOperationRepository operationRepository) {
        this.accountRepository = accountRepository;
        this.operationRepository = operationRepository;
    }

    @QueryHandler
    public Account[] on(GetAllAccountsQuery query) {
        return accountRepository.findAll().toArray(new Account[0]);
    }

    @QueryHandler
    public AccountStatementResponseDTO on(GetAccountStatementQuery query) {
        Account account = accountRepository.findById(query.accountId())
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + query.accountId()));
        List<AccountOperation> operations = operationRepository.findByAccountIdOrderByDateDesc(query.accountId());
        return new AccountStatementResponseDTO(account, operations);
    }

    @QueryHandler
    public AccountOperation on(WatchEventQuery query) {
        // Subscription query initial response; live updates are emitted from the event handler.
        return null;
    }
}
