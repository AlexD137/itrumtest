package ru.jmdevelop.itrumtest.event;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.Instant;
import java.util.UUID;

@Getter
@NoArgsConstructor
@ToString
public class WalletCreatedEvent implements WalletEvent {
    private UUID eventId;
    private UUID walletId;
    private Instant timestamp;

    public WalletCreatedEvent(UUID walletId) {
        this.eventId = UUID.randomUUID();
        this.walletId = walletId;
        this.timestamp = Instant.now();
    }

    @Override
    public String getType() { return "WALLET_CREATED"; }
}
