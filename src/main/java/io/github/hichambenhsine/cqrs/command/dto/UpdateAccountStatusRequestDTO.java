package io.github.hichambenhsine.cqrs.command.dto;

import io.github.hichambenhsine.cqrs.enums.AccountStatus;

public record UpdateAccountStatusRequestDTO(
        String accountId,
        AccountStatus status
) {
}
