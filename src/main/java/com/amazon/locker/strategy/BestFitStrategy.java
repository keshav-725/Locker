package com.amazon.locker.strategy;

import com.amazon.locker.domain.Locker;
import com.amazon.locker.domain.LockerLocation;
import com.amazon.locker.enums.LockerSize;
import com.amazon.locker.enums.LockerState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Picks the smallest free locker that fits, escalating to larger sizes if needed. */
public class BestFitStrategy implements AllocationStrategy {

    @Override
    public Locker allocate(LockerLocation location, LockerSize pkgSize) {
        List<Locker> candidates = new ArrayList<>();
        for (Locker locker : location.getLockers()) {
            if (locker.getSize().fits(pkgSize) && locker.getState() == LockerState.EMPTY) {
                candidates.add(locker);
            }
        }
        candidates.sort(Comparator.comparingInt(l -> l.getSize().getRank()));
        for (Locker locker : candidates) {
            if (locker.tryReserve()) {
                return locker; // atomic; if a race lost it, try the next
            }
        }
        return null;
    }
}
