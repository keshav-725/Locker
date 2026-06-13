package com.amazon.locker.service;

import com.amazon.locker.domain.Locker;
import com.amazon.locker.domain.LockerLocation;
import com.amazon.locker.enums.LockerSize;
import com.amazon.locker.enums.ReservationStatus;
import com.amazon.locker.exception.NoLockerAvailableException;
import com.amazon.locker.model.Reservation;
import com.amazon.locker.strategy.AllocationStrategy;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Allocates lockers and tracks reservations; idempotent per orderId. */
public class ReservationService {

    private final Map<String, Reservation> reservations = new ConcurrentHashMap<>();
    private final Map<String, Reservation> byOrder = new ConcurrentHashMap<>();
    private final AllocationStrategy strategy;
    private final long holdSeconds;

    public ReservationService(AllocationStrategy strategy, long holdSeconds) {
        this.strategy = strategy;
        this.holdSeconds = holdSeconds;
    }

    public Reservation reserve(LockerLocation location, String orderId, LockerSize size) {
        Reservation existing = byOrder.get(orderId);
        if (existing != null && existing.getStatus() == ReservationStatus.PENDING) {
            return existing; // idempotent retry
        }

        Locker locker = strategy.allocate(location, size);
        if (locker == null) {
            throw new NoLockerAvailableException(
                    "No locker of size >= " + size + " at " + location.getId());
        }

        Reservation r = new Reservation(
                UUID.randomUUID().toString(), orderId, locker.getId(),
                location.getId(), size, Instant.now().plusSeconds(holdSeconds));
        reservations.put(r.getId(), r);
        byOrder.put(orderId, r);
        return r;
    }

    public Reservation get(String id) {
        return reservations.get(id);
    }

    public Collection<Reservation> all() {
        return reservations.values();
    }
}
