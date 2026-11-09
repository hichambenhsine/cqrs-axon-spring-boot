package io.github.hichambenhsine.cqrs.query.repositories;

import io.github.hichambenhsine.cqrs.query.entities.AccountOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountOperationRepository extends JpaRepository<AccountOperation, Long> {
    List<AccountOperation> findByAccountIdOrderByDateDesc(String accountId);
}
