package io.github.hichambenhsine.cqrs.query.repositories;

import io.github.hichambenhsine.cqrs.query.entities.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, String> {
}
