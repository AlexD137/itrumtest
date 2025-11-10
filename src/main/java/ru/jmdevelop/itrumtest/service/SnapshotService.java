package ru.jmdevelop.itrumtest.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


@Slf4j
@Service
@RequiredArgsConstructor
public class SnapshotService {
    //TODO
//    private final WalletRepository walletRepository;
//
//    private final Map<UUID, Wallet> pendingSnapshots = new ConcurrentHashMap<>();
//
//    public void scheduleSnapshotUpdate(Wallet wallet) {
//        pendingSnapshots.put(wallet.getId(), wallet);
//    }
//
//    @Scheduled(fixedRateString = "${app.event-sourcing.snapshot.update-interval-ms:1000}")
//    @Transactional
//    public void updateSnapshotsBatch() {
//        if (pendingSnapshots.isEmpty()) {
//            return;
//        }
//
//        int batchSize = Math.min(pendingSnapshots.size(),
//                Integer.getInteger("app.event-sourcing.snapshot.batch-update-size", 50));
//
//        var batch = pendingSnapshots.values().stream()
//                .limit(batchSize)
//                .toList();
//
//        log.debug("Updating {} snapshots", batch.size());
//
//        try {
//            walletRepository.saveAll(batch);
//
//            batch.forEach(wallet -> pendingSnapshots.remove(wallet.getId()));
//
//            log.debug("Successfully updated {} snapshots", batch.size());
//        } catch (Exception e) {
//            log.error("Failed to update snapshots: {}", e.getMessage());
//        }
//    }
//
//    public int getPendingSnapshotsCount() {
//        return pendingSnapshots.size();
//    }
}