package io.github.hichambenhsine.cqrs.command.dto;

public record AddAccountRequestDTO(
        double initialBalance,
        String currency
) {
}
