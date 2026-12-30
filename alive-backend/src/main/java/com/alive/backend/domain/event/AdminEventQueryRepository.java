package com.alive.backend.domain.event;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.dto.admin.AdminEventPage;
import com.alive.backend.dto.admin.AdminEventStats;
import com.alive.backend.dto.admin.AdminEventStats.Day;
import com.alive.backend.dto.admin.AdminEventSummaryResponse;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminEventQueryRepository {

    // Use Hibernate for both list and detail so LocalDateTime values share the JDBC time zone.
    private static final String SUMMARY = """
            select e.id, u.id, u.displayName, u.mobileMasked, e.missedDays, cast(e.status as string),
                   e.eventDate, e.latestCheckinAt,
                   (select count(g) from GuardianBinding g where g.userId = u.id and g.status = BOUND),
                   (select count(n) from NotificationTask n
                    where n.businessType = 'SAFETY_EVENT' and n.businessId = e.id),
                   e.createdAt
            """;
    private static final String FROM = " from SafetyEvent e join UserAccount u on u.id = e.userId where 1=1 ";
    private static final String ORDER = " order by e.createdAt desc, e.id desc";
    private final EntityManager entityManager;
    private final Clock clock;

    public List<AdminEventSummaryResponse> listAll() {
        return entityManager.createQuery(SUMMARY + FROM + ORDER, AdminEventSummaryResponse.class).getResultList();
    }

    public AdminEventPage search(int page, int size, String status, String keyword) {
        Map<String, Object> params = new HashMap<>();
        String from = FROM;
        if ("ACTIVE".equals(status)) {
            from += " and e.status in :active";
            params.put("active", SafetyEventStatus.ACTIVE);
        } else if (!status.isBlank()) {
            try {
                params.put("status", SafetyEventStatus.valueOf(status));
            } catch (IllegalArgumentException ex) {
                throw new BusinessException(ErrorCode.INVALID_REQUEST);
            }
            from += " and e.status = :status";
        }

        if (!keyword.isBlank()) {
            // LOCATE treats %, _ and backslashes as literal characters.
            from += " and (locate(lower(:term), lower(u.displayName)) > 0 or locate(:term, u.mobileMasked) > 0";
            params.put("term", keyword.strip());
            try {
                params.put("id", Long.parseLong(keyword.strip()));
                from += " or e.id = :id or u.id = :id";
            } catch (NumberFormatException ignored) {
                // Text and numbers outside the bigint range can still be display names.
            }
            from += ")";
        }

        var count = entityManager.createQuery("select count(e)" + from, Long.class);
        params.forEach(count::setParameter);
        long total = count.getSingleResult();
        long offset = (page - 1L) * size;
        if (offset >= total) {
            return new AdminEventPage(List.of(), total);
        }
        if (offset > Integer.MAX_VALUE) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        var items = entityManager.createQuery(SUMMARY + from + ORDER, AdminEventSummaryResponse.class);
        params.forEach(items::setParameter);
        return new AdminEventPage(items.setFirstResult((int) offset).setMaxResults(size).getResultList(), total);
    }

    public AdminEventStats stats() {
        LocalDate today = LocalDate.now(clock);
        Totals counts = entityManager.createQuery("""
                select count(e),
                       count(case when e.status in :active then 1 end),
                       count(case when e.status = UNREACHABLE then 1 end),
                       count(case when e.status = CLOSED then 1 end),
                       count(case when e.status = SAFE_CONFIRMED then 1 end),
                       (select count(n) from NotificationTask n where n.businessType = 'SAFETY_EVENT'),
                       (select count(n) from NotificationTask n
                         where n.businessType = 'SAFETY_EVENT' and n.sendStatus = FAILED)
                  from SafetyEvent e
                """, Totals.class)
                .setParameter("active", SafetyEventStatus.ACTIVE).getSingleResult();
        return new AdminEventStats(counts.total(), counts.active(), counts.unreachable(), counts.closed(),
                counts.safeConfirmed(), counts.notifications(), counts.failedNotifications(), trend(today));
    }

    private List<Day> trend(LocalDate today) {
        LocalDate start = today.minusDays(6);
        // Bucket by the original event date. Active counts reflect each cohort's current status.
        List<Day> days = entityManager.createQuery("""
                select e.eventDate, count(e), count(case when e.status in :active then 1 end)
                  from SafetyEvent e
                 where e.eventDate between :start and :today
                 group by e.eventDate
                """, Day.class)
                .setParameter("active", SafetyEventStatus.ACTIVE)
                .setParameter("start", start)
                .setParameter("today", today)
                .getResultList();
        Map<LocalDate, Day> byDate = new HashMap<>();
        days.forEach(day -> byDate.put(day.date(), day));
        return start.datesUntil(today.plusDays(1))
                .map(date -> byDate.getOrDefault(date, new Day(date, 0L, 0L)))
                .toList();
    }

    private record Totals(Long total, Long active, Long unreachable, Long closed, Long safeConfirmed,
                          Long notifications, Long failedNotifications) {}
}
