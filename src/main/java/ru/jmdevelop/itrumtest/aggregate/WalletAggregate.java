package ru.jmdevelop.itrumtest.aggregate;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import ru.jmdevelop.itrumtest.event.*;
import ru.jmdevelop.itrumtest.exception.InsufficientFundsException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Getter
public class WalletAggregate {

    private UUID walletId;
    private BigDecimal balance;
    private long version;
    private final List<WalletEvent> pendingEvents = new ArrayList<>();

    public WalletAggregate(UUID walletId) {
        this.walletId = walletId;
        this.balance = BigDecimal.ZERO;
        this.version = 0;
    }

    public static WalletAggregate recreateFromEvents(UUID walletId, List<WalletEvent> events) {
        WalletAggregate aggregate = new WalletAggregate(walletId);
        for (WalletEvent event : events) {
            aggregate.applyEvent(event, false);
        }
        return aggregate;
    }

    public void createWallet() {
        if (version > 0) {
            log.warn("Wallet {} already exists", walletId);
            return;
        }
        addEvent(new WalletCreatedEvent(walletId));
    }

    public void deposit(BigDecimal amount) {
        validateAmount(amount);
        // Автоматически создаем кошелек если не существует
        if (version == 0) {
            createWallet();
        }
        addEvent(new DepositEvent(walletId, amount));
    }

    public void withdraw(BigDecimal amount) {
        validateAmount(amount);
        // Автоматически создаем кошелек если не существует
        if (version == 0) {
            createWallet();
        }
        if (balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }
        addEvent(new WithdrawEvent(walletId, amount));
    }

    private void applyEvent(WalletEvent event, boolean isNew) {
        if (event instanceof WalletCreatedEvent) {
            this.balance = BigDecimal.ZERO;
        } else if (event instanceof DepositEvent depositEvent) {
            this.balance = this.balance.add(depositEvent.getAmount());
        } else if (event instanceof WithdrawEvent withdrawEvent) {
            this.balance = this.balance.subtract(withdrawEvent.getAmount());
        }

        this.version++;

        if (isNew) {
            pendingEvents.add(event);
        }
    }

    private void addEvent(WalletEvent event) {
        applyEvent(event, true);
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
    }

    public List<WalletEvent> getPendingEvents() {
        return new ArrayList<>(pendingEvents);
    }

    public void clearPendingEvents() {
        pendingEvents.clear();
    }
}