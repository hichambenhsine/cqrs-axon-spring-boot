package io.github.hichambenhsine.cqrs.command.commands;

import io.github.hichambenhsine.cqrs.enums.AccountStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record UpdateAccountStatusCommand(
        @TargetAggregateIdentifier String id,
        AccountStatus status
) {
}
