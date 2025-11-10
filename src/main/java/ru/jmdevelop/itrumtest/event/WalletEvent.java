package ru.jmdevelop.itrumtest.event;

import java.time.Instant;
import java.util.UUID;

public interface WalletEvent {
    UUID getWalletId();
    Instant getTimestamp();
    String getType();
}