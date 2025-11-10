package ru.jmdevelop.itrumtest.event;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@NoArgsConstructor
@ToString
public class DepositEvent implements WalletEvent {
    private UUID eventId;
    private UUID walletId;
    private BigDecimal amount;
    private Instant timestamp;

    public DepositEvent(UUID walletId, BigDecimal amount) {
        this.eventId = UUID.randomUUID();
        this.walletId = walletId;
        this.amount = amount;
        this.timestamp = Instant.now();
    }

    @Override
    public String getType() { return "DEPOSIT"; }
}