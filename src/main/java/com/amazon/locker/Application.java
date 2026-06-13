package com.amazon.locker;

import com.amazon.locker.domain.Locker;
import com.amazon.locker.domain.LockerLocation;
import com.amazon.locker.enums.LockerSize;
import com.amazon.locker.exception.InvalidCodeException;
import com.amazon.locker.exception.NoLockerAvailableException;
import com.amazon.locker.service.AuditLog;
import com.amazon.locker.service.CodeService;
import com.amazon.locker.service.LocationSearchService;
import com.amazon.locker.service.LockerService;
import com.amazon.locker.service.NotificationService;
import com.amazon.locker.service.ReservationService;
import com.amazon.locker.strategy.BestFitStrategy;

/** Runnable demo wiring all modules together. */
public class Application {

    public static void main(String[] args) {
        LocationSearchService search = new LocationSearchService();
        ReservationService resSvc = new ReservationService(new BestFitStrategy(), 3600);
        CodeService codeSvc = new CodeService(72 * 3600);
        LockerService svc = new LockerService(
                search, resSvc, codeSvc, new NotificationService(), new AuditLog());

        // Build a location with mixed locker sizes.
        LockerLocation loc = new LockerLocation("LOC-1", 17.385, 78.486, "Hyderabad Hub");
        int n = 0;
        LockerSize[] sizes = {LockerSize.S, LockerSize.S, LockerSize.M, LockerSize.L, LockerSize.XL};
        for (LockerSize sz : sizes) {
            loc.addLocker(new Locker("LK-" + (++n), loc.getId(), sz));
        }
        svc.indexLocation(loc);

        System.out.println("=== Nearby search ===");
        for (LockerLocation l : search.nearby(17.4, 78.5, 3)) {
            System.out.println("  " + l.getId() + " (" + l.getAddress() + ")");
        }

        System.out.println("\n=== Happy path: reserve -> deposit -> pickup ===");
        String drop = svc.createReservationAndDropCode("LOC-1", "ORDER-100", LockerSize.S);
        String[] parts = drop.split("@");
        String dropCode = parts[0];
        String lockerId = parts[1];
        String pickup = svc.deposit(lockerId, dropCode, "PKG-100");
        svc.pickup(lockerId, pickup);

        System.out.println("\n=== Best-fit + escalation when small lockers run out ===");
        svc.createReservationAndDropCode("LOC-1", "ORDER-101", LockerSize.S);
        try {
            String d = svc.createReservationAndDropCode("LOC-1", "ORDER-102", LockerSize.S);
            System.out.println("  ORDER-102 allocated (escalated size) at " + d.split("@")[1]);
        } catch (NoLockerAvailableException e) {
            System.out.println("  " + e.getMessage());
        }

        System.out.println("\n=== Wrong code is rejected ===");
        String d2 = svc.createReservationAndDropCode("LOC-1", "ORDER-103", LockerSize.L);
        String lk2 = d2.split("@")[1];
        try {
            codeSvc.validate(lk2, "000000");
        } catch (InvalidCodeException e) {
            System.out.println("  Rejected: " + e.getMessage());
        }

        System.out.println("\nDemo complete.");
    }
}
