package com.alive.backend.domain.checkin;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CheckinRecordRepository extends JpaRepository<CheckinRecord, Long> {

    boolean existsByUserIdAndCheckinDate(Long userId, LocalDate checkinDate);

    java.util.Optional<CheckinRecord> findFirstByUserIdOrderByCheckinDateDescCheckinTimeDesc(Long userId);

    List<CheckinRecord> findTop5ByUserIdOrderByCheckinDateDescCheckinTimeDesc(Long userId);
}
