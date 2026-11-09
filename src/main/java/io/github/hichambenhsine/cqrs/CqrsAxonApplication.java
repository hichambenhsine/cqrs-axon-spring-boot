package io.github.hichambenhsine.cqrs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;

@SpringBootApplication
@EntityScan(basePackages = {
        "io.github.hichambenhsine.cqrs",
        "org.axonframework.eventsourcing.eventstore.jpa",
        "org.axonframework.eventhandling.tokenstore.jpa",
        "org.axonframework.modelling.saga.repository.jpa"
})
public class CqrsAxonApplication {

    public static void main(String[] args) {
        SpringApplication.run(CqrsAxonApplication.class, args);
    }
}
