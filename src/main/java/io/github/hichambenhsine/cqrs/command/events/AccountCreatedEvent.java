package io.github.hichambenhsine.cqrs.command.events;

import io.github.hichambenhsine.cqrs.enums.AccountStatus;

public record AccountCreatedEvent(
        String id,
        double initialBalance,
        AccountStatus status,
        String currency
) {
}
