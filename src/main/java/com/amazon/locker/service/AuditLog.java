package com.amazon.locker.service;

import java.time.Instant;

/** Append-only audit trail for every locker operation. */
public class AuditLog {
    public void record(String event) {
        System.out.println("  [AUDIT " + Instant.now() + "] " + event);
    }
}
