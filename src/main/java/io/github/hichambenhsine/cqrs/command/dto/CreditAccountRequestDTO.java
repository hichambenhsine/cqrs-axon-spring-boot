package io.github.hichambenhsine.cqrs.command.dto;

public record CreditAccountRequestDTO(
        String accountId,
        double amount,
        String currency
) {
}
