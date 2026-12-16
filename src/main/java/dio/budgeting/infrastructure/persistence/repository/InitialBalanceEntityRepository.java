package dio.budgeting.infrastructure.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import dio.budgeting.infrastructure.persistence.entity.InitialBalanceEntity;

public interface InitialBalanceEntityRepository extends JpaRepository<InitialBalanceEntity, UUID> {
}