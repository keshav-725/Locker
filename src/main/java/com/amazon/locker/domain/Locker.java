package com.amazon.locker.domain;

import com.amazon.locker.enums.LockerSize;
import com.amazon.locker.enums.LockerState;
import com.amazon.locker.exception.IllegalStateTransitionException;

import java.util.concurrent.locks.ReentrantLock;

/** A single physical locker compartment with concurrency-safe state transitions. */
public class Locker {

    private final String id;
    private final String locationId;
    private final LockerSize size;
    private volatile LockerState state = LockerState.EMPTY;
    private volatile String currentPackageId;
    private final ReentrantLock lock = new ReentrantLock();

    public Locker(String id, String locationId, LockerSize size) {
        this.id = id;
        this.locationId = locationId;
        this.size = size;
    }

    public String getId() { return id; }
    public String getLocationId() { return locationId; }
    public LockerSize getSize() { return size; }
    public LockerState getState() { return state; }
    public String getCurrentPackageId() { return currentPackageId; }

    /** Atomic reserve: succeeds only if currently EMPTY. */
    public boolean tryReserve() {
        lock.lock();
        try {
            if (state == LockerState.EMPTY) {
                state = LockerState.RESERVED;
                return true;
            }
            return false;
        } finally {
            lock.unlock();
        }
    }

    public void markOccupied(String packageId) {
        lock.lock();
        try {
            if (state != LockerState.RESERVED) {
                throw new IllegalStateTransitionException(
                        "Deposit requires RESERVED, was " + state);
            }
            state = LockerState.OCCUPIED;
            currentPackageId = packageId;
        } finally {
            lock.unlock();
        }
    }

    public void markEmpty() {
        lock.lock();
        try {
            state = LockerState.EMPTY;
            currentPackageId = null;
        } finally {
            lock.unlock();
        }
    }

    public void setOutOfService() {
        lock.lock();
        try {
            state = LockerState.OUT_OF_SERVICE;
        } finally {
            lock.unlock();
        }
    }

    /** Simulates the IoT hardware command to physically open the door. */
    public void open() {
        System.out.println("  [HW] Locker " + id + " physically OPENED.");
    }
}
