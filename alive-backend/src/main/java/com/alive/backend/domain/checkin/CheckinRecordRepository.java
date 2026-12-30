package com.alive.backend.domain.checkin;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CheckinRecordRepository extends JpaRepository<CheckinRecord, Long> {

    boolean existsByUserIdAndCheckinDate(Long userId, LocalDate checkinDate);

    List<CheckinRecord> findByUserIdOrderByCheckinDateDesc(Long userId, Limit limit);
}
