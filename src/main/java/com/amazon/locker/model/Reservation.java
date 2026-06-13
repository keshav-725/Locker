package com.amazon.locker.model;

import com.amazon.locker.enums.LockerSize;
import com.amazon.locker.enums.ReservationStatus;

import java.time.Instant;

/** A hold on a specific locker for an order, with a pickup expiry window. */
public class Reservation {

    private final String id;
    private final String orderId;
    private final String lockerId;
    private final String locationId;
    private final LockerSize size;
    private final Instant expiry;
    private volatile ReservationStatus status = ReservationStatus.PENDING;
    private volatile String packageId;

    public Reservation(String id, String orderId, String lockerId, String locationId,
                       LockerSize size, Instant expiry) {
        this.id = id;
        this.orderId = orderId;
        this.lockerId = lockerId;
        this.locationId = locationId;
        this.size = size;
        this.expiry = expiry;
    }

    public String getId() { return id; }
    public String getOrderId() { return orderId; }
    public String getLockerId() { return lockerId; }
    public String getLocationId() { return locationId; }
    public LockerSize getSize() { return size; }
    public Instant getExpiry() { return expiry; }
    public ReservationStatus getStatus() { return status; }
    public void setStatus(ReservationStatus status) { this.status = status; }
    public String getPackageId() { return packageId; }
    public void setPackageId(String packageId) { this.packageId = packageId; }
}
