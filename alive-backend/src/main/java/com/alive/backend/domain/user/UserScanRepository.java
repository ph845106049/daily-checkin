package com.alive.backend.domain.user;

import com.alive.backend.domain.checkin.CheckinRecord;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.guardian.GuardianBinding;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface UserScanRepository extends Repository<UserAccount, Long> {

    interface Candidate {
        Long getId();
        String getTimezone();
    }

    @Query("""
            select u.id as id, u.timezone as timezone from UserAccount u
            where u.status = :status and u.id > :afterId order by u.id
            """)
    List<Candidate> findCandidates(UserStatus status, long afterId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccount u where u.status = :status and u.id in :ids order by u.id")
    List<UserAccount> lockUsers(UserStatus status, Collection<Long> ids);

    @Query("select c.userId from CheckinRecord c where c.userId in :ids and c.checkinDate = :day")
    List<Long> findCheckedInUsers(Collection<Long> ids, LocalDate day);

    @Query(value = """
            select c.* from checkin_record c
            join (select user_id, max(checkin_date) as last_day from checkin_record
                  where user_id in (:ids) group by user_id) latest
              on c.user_id = latest.user_id and c.checkin_date = latest.last_day
            """, nativeQuery = true)
    List<CheckinRecord> findLatestCheckins(Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select e from SafetyEvent e where e.userId in :ids
            and (e.status in :active or e.eventDate >= :firstDay or e.closedAt >= :since)
            order by e.id desc
            """)
    List<SafetyEvent> lockRelevantEvents(
            Collection<Long> ids, Collection<SafetyEventStatus> active, LocalDate firstDay, LocalDateTime since);

    @Query("select g from GuardianBinding g where g.userId in :ids and g.status = :status order by g.id desc")
    List<GuardianBinding> findGuardians(Collection<Long> ids, GuardianBindingStatus status);
}
