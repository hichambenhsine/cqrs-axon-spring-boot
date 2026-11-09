package io.github.hichambenhsine.cqrs.command.events;

public record AccountCreditedEvent(
        String id,
        double amount,
        String currency
) {
}
