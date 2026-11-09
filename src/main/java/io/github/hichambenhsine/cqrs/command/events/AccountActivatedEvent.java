package io.github.hichambenhsine.cqrs.command.events;

import io.github.hichambenhsine.cqrs.enums.AccountStatus;

public record AccountActivatedEvent(
        String id,
        AccountStatus status
) {
}
