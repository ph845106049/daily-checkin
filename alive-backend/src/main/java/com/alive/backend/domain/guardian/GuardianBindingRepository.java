package com.alive.backend.domain.guardian;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuardianBindingRepository extends JpaRepository<GuardianBinding, Long> {

    List<GuardianBinding> findAllByUserIdOrderByCreatedAtDesc(Long userId);

    List<GuardianBinding> findAllByUserIdAndStatusOrderByCreatedAtDesc(Long userId, GuardianBindingStatus status);

    Optional<GuardianBinding> findFirstByUserIdAndMobileAndStatus(Long userId, String mobile, GuardianBindingStatus status);

    long countByUserIdAndStatusIn(Long userId, Collection<GuardianBindingStatus> statuses);
}
