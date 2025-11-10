package ru.jmdevelop.itrumtest.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.jmdevelop.itrumtest.aggregate.WalletAggregate;
import ru.jmdevelop.itrumtest.dto.WalletOperationRequest;
import ru.jmdevelop.itrumtest.entity.Wallet;
import ru.jmdevelop.itrumtest.event.*;
import ru.jmdevelop.itrumtest.event.EventStoreRepository;
import ru.jmdevelop.itrumtest.exception.ServiceOverloadedException;
import ru.jmdevelop.itrumtest.exception.WalletNotFoundException;
import ru.jmdevelop.itrumtest.repo.WalletRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventSourcingWalletService {

    private final EventStoreRepository eventStore;
    private final WalletRepository walletRepository;

    private final LinkedBlockingQueue<WalletOperationRequest> operationQueue = new LinkedBlockingQueue<>(100_000);
    private final ConcurrentHashMap<UUID, WalletAggregate> aggregateCache = new ConcurrentHashMap<>();
    private static final int MAX_CACHE_SIZE = 10_000;
    private long totalProcessedEvents = 0;

    public Wallet processOperation(WalletOperationRequest request) {

        int queueSize = operationQueue.size();
        if (queueSize > 90_000) {
            throw new ServiceOverloadedException("Service overloaded. Please try again later.");
        }

        validateRequest(request);

        Wallet immediateResult = processOperationImmediate(request);

        if (!operationQueue.offer(request)) {
            log.warn("Queue is full, but operation was processed immediately");
        }

        return immediateResult;
    }

    private Wallet processOperationImmediate(WalletOperationRequest request) {
        WalletAggregate aggregate = getCachedAggregate(request.getWalletId());

        if (aggregate.getVersion() == 0) {
            aggregate.createWallet();
        }

        executeOperation(aggregate, request);
        return toWallet(aggregate);
    }

    @Scheduled(fixedRate = 10)
    @Transactional
    public void processEventBatch() {
        List<WalletOperationRequest> batch = new ArrayList<>();
        operationQueue.drainTo(batch, 1000);

        if (batch.isEmpty()) return;

        for (WalletOperationRequest request : batch) {
            try {
                processOperationPersistent(request);
            } catch (Exception e) {
                log.error("Failed to process event for wallet {}: {}",
                        request.getWalletId(), e.getMessage());
            }
        }

        totalProcessedEvents += batch.size();

        if (aggregateCache.size() > MAX_CACHE_SIZE) {
            evictOldAggregates();
        }
    }

    private void processOperationPersistent(WalletOperationRequest request) {
        UUID walletId = request.getWalletId();

        List<WalletEvent> storedEvents = loadEventsFromStore(walletId);
        WalletAggregate aggregate;

        if (storedEvents.isEmpty()) {
            aggregate = new WalletAggregate(walletId);
            aggregate.createWallet();
        } else {
            aggregate = WalletAggregate.recreateFromEvents(walletId, storedEvents);
        }

        executeOperation(aggregate, request);
        saveEvents(aggregate);

        Wallet snapshot = toWallet(aggregate);
        walletRepository.save(snapshot);

        updateCache(walletId, aggregate);

        aggregate.clearPendingEvents();
    }

    @Transactional(readOnly = true)
    public Wallet getWallet(UUID walletId) {
        WalletAggregate aggregate = aggregateCache.get(walletId);
        if (aggregate != null) {
            return toWallet(aggregate);
        }

        return walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found: " + walletId));
    }

    private WalletAggregate getCachedAggregate(UUID walletId) {
        return aggregateCache.computeIfAbsent(walletId, id -> {
            List<WalletEvent> events = loadEventsFromStore(walletId);
            if (events.isEmpty()) {
                return new WalletAggregate(walletId);
            }
            return WalletAggregate.recreateFromEvents(walletId, events);
        });
    }

    private void updateCache(UUID walletId, WalletAggregate aggregate) {
        if (aggregateCache.size() < MAX_CACHE_SIZE) {
            aggregateCache.put(walletId, aggregate);
        }
    }

    private void evictOldAggregates() {
        int currentSize = aggregateCache.size();
        if (currentSize <= MAX_CACHE_SIZE) {
            return;
        }

        int evictCount = Math.min(1000, currentSize - MAX_CACHE_SIZE);
        Iterator<UUID> iterator = aggregateCache.keySet().iterator();

        for (int i = 0; i < evictCount && iterator.hasNext(); i++) {
            UUID walletId = iterator.next();
            iterator.remove();
        }

        log.debug("Evicted {} aggregates from cache. New size: {}", evictCount, aggregateCache.size());
    }

    private void executeOperation(WalletAggregate aggregate, WalletOperationRequest request) {
        switch (request.getOperationType()) {
            case DEPOSIT -> aggregate.deposit(request.getAmount());
            case WITHDRAW -> aggregate.withdraw(request.getAmount());
            default -> throw new IllegalArgumentException("Unknown operation type: " + request.getOperationType());
        }
    }

    private List<WalletEvent> loadEventsFromStore(UUID walletId) {
        return eventStore.findByWalletIdOrderByVersionAsc(walletId)
                .stream()
                .map(this::toWalletEvent)
                .toList();
    }

    private void saveEvents(WalletAggregate aggregate) {
        for (WalletEvent event : aggregate.getPendingEvents()) {
            WalletEventEntity entity = toEventEntity(event, aggregate.getVersion());
            eventStore.save(entity);
        }
    }

    private void validateRequest(WalletOperationRequest request) {
        if (request.getWalletId() == null) {
            throw new IllegalArgumentException("Wallet ID is required");
        }
        if (request.getOperationType() == null) {
            throw new IllegalArgumentException("Operation type is required");
        }
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
    }

    private WalletEvent toWalletEvent(WalletEventEntity entity) {
        return switch (entity.getEventType()) {
            case "WALLET_CREATED" -> new WalletCreatedEvent(entity.getWalletId());
            case "DEPOSIT" -> new DepositEvent(entity.getWalletId(), entity.getAmount());
            case "WITHDRAW" -> new WithdrawEvent(entity.getWalletId(), entity.getAmount());
            default -> throw new IllegalArgumentException("Unknown event type: " + entity.getEventType());
        };
    }

    private WalletEventEntity toEventEntity(WalletEvent event, long version) {
        WalletEventEntity entity = new WalletEventEntity();
        entity.setEventId(UUID.randomUUID());
        entity.setWalletId(event.getWalletId());
        entity.setEventType(event.getType());
        entity.setVersion(version);
        entity.setTimestamp(event.getTimestamp());

        if (event instanceof DepositEvent depositEvent) {
            entity.setAmount(depositEvent.getAmount());
        } else if (event instanceof WithdrawEvent withdrawEvent) {
            entity.setAmount(withdrawEvent.getAmount());
        }

        return entity;
    }

    private Wallet toWallet(WalletAggregate aggregate) {
        return Wallet.builder()
                .id(aggregate.getWalletId())
                .balance(aggregate.getBalance())
                .version(aggregate.getVersion())
                .build();
    }
}