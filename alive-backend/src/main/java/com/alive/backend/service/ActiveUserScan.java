package com.alive.backend.service;

import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserScanRepository;
import com.alive.backend.domain.user.UserStatus;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

@Component
@RequiredArgsConstructor
class ActiveUserScan {

    static final int BATCH_SIZE = 200;
    private final UserScanRepository repository;
    private final TransactionOperations transactions;

    int scan(Predicate<String> matchesZone, Consumer<List<UserAccount>> process) {
        int scanned = 0;
        long cursor = 0;
        while (true) {
            var page = repository.findCandidates(UserStatus.ACTIVE, cursor, PageRequest.ofSize(BATCH_SIZE));
            scanned += page.size();
            var ids = page.stream()
                    .filter(candidate -> matchesZone.test(candidate.getTimezone()))
                    .map(UserScanRepository.Candidate::getId)
                    .toList();
            if (!ids.isEmpty()) {
                // Lock in user ID order before reading check-ins or previous tasks. Each batch
                // commits independently so interactive check-ins never wait for a full scan.
                transactions.executeWithoutResult(status -> {
                    var users = repository.lockUsers(UserStatus.ACTIVE, ids);
                    if (!users.isEmpty()) {
                        process.accept(users);
                    }
                });
            }
            if (page.size() < BATCH_SIZE) {
                return scanned;
            }
            cursor = page.getLast().getId();
        }
    }
}
