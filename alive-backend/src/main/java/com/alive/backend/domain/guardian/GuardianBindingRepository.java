package com.alive.backend.domain.guardian;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuardianBindingRepository extends JpaRepository<GuardianBinding, Long> {

    List<GuardianBinding> findAllByUserIdOrderByCreatedAtDesc(Long userId);

    List<GuardianBinding> findAllByUserIdAndStatusInOrderByCreatedAtDescIdDesc(
            Long userId, Collection<GuardianBindingStatus> statuses);

    Optional<GuardianBinding> findByIdAndUserId(Long id, Long userId);


    Optional<GuardianBinding> findFirstByUserIdAndMobileAndStatus(Long userId, String mobile, GuardianBindingStatus status);
}
