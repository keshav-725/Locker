package com.amazon.locker.strategy;

import com.amazon.locker.domain.Locker;
import com.amazon.locker.domain.LockerLocation;
import com.amazon.locker.enums.LockerSize;

/** Strategy for choosing and atomically reserving a locker at a location. */
public interface AllocationStrategy {
    /** Reserve a suitable locker atomically; return it, or null if none available. */
    Locker allocate(LockerLocation location, LockerSize pkgSize);
}
