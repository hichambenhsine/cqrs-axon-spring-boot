package io.github.hichambenhsine.cqrs.query.dto;

import io.github.hichambenhsine.cqrs.query.entities.Account;
import io.github.hichambenhsine.cqrs.query.entities.AccountOperation;

import java.util.List;

public record AccountStatementResponseDTO(
        Account account,
        List<AccountOperation> operations
) {
}
