package app.dongjeon.domain.suggestion.repository;

import app.dongjeon.domain.suggestion.entity.StoreSuggestion;
import app.dongjeon.domain.suggestion.entity.StoreSuggestionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface StoreSuggestionRepository extends JpaRepository<StoreSuggestion, Integer> {

    long countByDeviceIdAndCreatedAtGreaterThanEqual(String deviceId, LocalDateTime from);

    List<StoreSuggestion> findAllByOrderByCreatedAtDescIdDesc();

    List<StoreSuggestion> findAllByStatusOrderByCreatedAtDescIdDesc(StoreSuggestionStatus status);

    List<StoreSuggestion> findAllByRegionCodeAndStatus(String regionCode, StoreSuggestionStatus status);
}
