package io.github.hichambenhsine.cqrs.command.events;

import io.github.hichambenhsine.cqrs.enums.AccountStatus;

public record AccountStatusUpdatedEvent(
        String id,
        AccountStatus status
) {
}
