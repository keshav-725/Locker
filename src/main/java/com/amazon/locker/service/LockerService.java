package com.amazon.locker.service;

import com.amazon.locker.domain.Locker;
import com.amazon.locker.domain.LockerLocation;
import com.amazon.locker.enums.CodeType;
import com.amazon.locker.enums.LockerSize;
import com.amazon.locker.enums.ReservationStatus;
import com.amazon.locker.model.Reservation;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Facade orchestrating the full flow:
 *   reserve + drop-code  ->  deposit + pickup-code  ->  pickup,
 * plus the expiry/reclamation job.
 */
public class LockerService {

    private final LocationSearchService search;
    private final ReservationService reservations;
    private final CodeService codes;
    private final NotificationService notifier;
    private final AuditLog audit;
    private final Map<String, Locker> lockerIndex = new ConcurrentHashMap<>();

    public LockerService(LocationSearchService search, ReservationService reservations,
                         CodeService codes, NotificationService notifier, AuditLog audit) {
        this.search = search;
        this.reservations = reservations;
        this.codes = codes;
        this.notifier = notifier;
        this.audit = audit;
    }

    public LocationSearchService getSearch() { return search; }
    public CodeService getCodes() { return codes; }

    public void indexLocation(LockerLocation loc) {
        search.register(loc);
        for (Locker l : loc.getLockers()) {
            lockerIndex.put(l.getId(), l);
        }
    }

    /** Step 1: reserve a locker for an order and issue a DROP code to the agent. */
    public String createReservationAndDropCode(String locationId, String orderId, LockerSize size) {
        LockerLocation loc = search.get(locationId);
        Reservation r = reservations.reserve(loc, orderId, size);
        String dropCode = codes.generate(r.getLockerId(), r.getId(), CodeType.DROP);
        audit.record("RESERVED locker=" + r.getLockerId() + " order=" + orderId + " res=" + r.getId());
        notifier.notifyUser("agent:" + orderId,
                "Drop package at locker " + r.getLockerId() + " code=" + dropCode);
        return dropCode + "@" + r.getLockerId(); // demo convenience: bundle code + locker
    }

    /** Step 2: agent deposits with DROP code; system issues a PICKUP code to the customer. */
    public String deposit(String lockerId, String dropCode, String packageId) {
        String resId = codes.validate(lockerId, dropCode);
        Reservation r = reservations.get(resId);
        Locker locker = lockerIndex.get(lockerId);
        locker.open();
        locker.markOccupied(packageId);
        r.setStatus(ReservationStatus.DEPOSITED);
        r.setPackageId(packageId);
        String pickupCode = codes.generate(lockerId, resId, CodeType.PICKUP);
        audit.record("DEPOSITED pkg=" + packageId + " locker=" + lockerId);
        notifier.notifyUser("customer:" + r.getOrderId(),
                "Pickup at locker " + lockerId + " code=" + pickupCode);
        return pickupCode;
    }

    /** Step 3: customer collects with the PICKUP code. */
    public void pickup(String lockerId, String pickupCode) {
        String resId = codes.validate(lockerId, pickupCode);
        Reservation r = reservations.get(resId);
        Locker locker = lockerIndex.get(lockerId);
        locker.open();
        locker.markEmpty();
        codes.invalidate(lockerId);
        r.setStatus(ReservationStatus.PICKED_UP);
        audit.record("PICKED_UP pkg=" + r.getPackageId() + " locker=" + lockerId);
        notifier.notifyUser("customer:" + r.getOrderId(),
                "Thanks! Package collected from " + lockerId);
    }

    /** Reclamation job: free deposited-but-unclaimed lockers whose window has passed. */
    public void reclaimExpired() {
        for (Reservation r : reservations.all()) {
            if (r.getStatus() == ReservationStatus.DEPOSITED && Instant.now().isAfter(r.getExpiry())) {
                Locker locker = lockerIndex.get(r.getLockerId());
                locker.markEmpty();
                codes.invalidate(r.getLockerId());
                r.setStatus(ReservationStatus.EXPIRED);
                audit.record("RECLAIMED locker=" + r.getLockerId() + " res=" + r.getId());
                notifier.notifyUser("customer:" + r.getOrderId(),
                        "Pickup window expired; package returning to sender.");
            }
        }
    }
}
