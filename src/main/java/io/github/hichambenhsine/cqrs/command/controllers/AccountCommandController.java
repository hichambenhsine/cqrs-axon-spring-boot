package io.github.hichambenhsine.cqrs.command.controllers;

import io.github.hichambenhsine.cqrs.command.commands.AddAccountCommand;
import io.github.hichambenhsine.cqrs.command.commands.CreditAccountCommand;
import io.github.hichambenhsine.cqrs.command.commands.DebitAccountCommand;
import io.github.hichambenhsine.cqrs.command.commands.UpdateAccountStatusCommand;
import io.github.hichambenhsine.cqrs.command.dto.AddAccountRequestDTO;
import io.github.hichambenhsine.cqrs.command.dto.CreditAccountRequestDTO;
import io.github.hichambenhsine.cqrs.command.dto.DebitAccountRequestDTO;
import io.github.hichambenhsine.cqrs.command.dto.UpdateAccountStatusRequestDTO;
import io.github.hichambenhsine.cqrs.enums.AccountStatus;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

@RestController
@RequestMapping("/commands/account")
public class AccountCommandController {

    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    public AccountCommandController(CommandGateway commandGateway, EventStore eventStore) {
        this.commandGateway = commandGateway;
        this.eventStore = eventStore;
    }

    @PostMapping("/create")
    public CompletableFuture<ResponseEntity<String>> createAccount(@RequestBody AddAccountRequestDTO request) {
        String accountId = UUID.randomUUID().toString();
        return commandGateway.send(new AddAccountCommand(
                        accountId,
                        request.initialBalance(),
                        request.currency(),
                        AccountStatus.CREATED
                ))
                .thenApply(result -> ResponseEntity.status(HttpStatus.CREATED).body(accountId));
    }

    @PutMapping("/credit")
    public CompletableFuture<ResponseEntity<String>> creditAccount(@RequestBody CreditAccountRequestDTO request) {
        return commandGateway.send(new CreditAccountCommand(
                        request.accountId(),
                        request.amount(),
                        request.currency()
                ))
                .thenApply(result -> ResponseEntity.accepted().body("Account credited"));
    }

    @PutMapping("/debit")
    public CompletableFuture<ResponseEntity<String>> debitAccount(@RequestBody DebitAccountRequestDTO request) {
        return commandGateway.send(new DebitAccountCommand(
                        request.accountId(),
                        request.amount(),
                        request.currency()
                ))
                .thenApply(result -> ResponseEntity.accepted().body("Account debited"));
    }

    @PutMapping("/status")
    public CompletableFuture<ResponseEntity<String>> updateStatus(@RequestBody UpdateAccountStatusRequestDTO request) {
        return commandGateway.send(new UpdateAccountStatusCommand(
                        request.accountId(),
                        request.status()
                ))
                .thenApply(result -> ResponseEntity.accepted().body("Account status updated"));
    }

    @GetMapping("/events/{accountId}")
    public Stream<?> events(@PathVariable String accountId) {
        return eventStore.readEvents(accountId).asStream()
                .map(event -> new EventSnapshot(
                        event.getPayloadType().getSimpleName(),
                        event.getPayload(),
                        event.getTimestamp()
                ));
    }

    private record EventSnapshot(String type, Object payload, java.time.Instant timestamp) {
    }
}
