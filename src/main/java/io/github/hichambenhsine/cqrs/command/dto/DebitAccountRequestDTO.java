package io.github.hichambenhsine.cqrs.command.dto;

public record DebitAccountRequestDTO(
        String accountId,
        double amount,
        String currency
) {
}
