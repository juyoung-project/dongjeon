package app.dongjeon.domain.store.repository;

import app.dongjeon.domain.store.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StoreRepository extends JpaRepository<Store, Integer> {
    boolean existsByBusinessNo(String businessNo);

    Optional<Store> findByUser_Id(Integer userId);
}
