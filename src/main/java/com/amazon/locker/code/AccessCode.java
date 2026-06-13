package com.amazon.locker.code;

import com.amazon.locker.enums.CodeStatus;
import com.amazon.locker.enums.CodeType;
import com.amazon.locker.exception.InvalidCodeException;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

/** A single-use access code: salted hash, TTL, and attempt lockout. */
public class AccessCode {

    public static final int MAX_ATTEMPTS = 5;

    private final String codeId;
    private final String lockerId;
    private final String reservationId;
    private final CodeType type;
    private final String codeHash;
    private final String salt;
    private final Instant expiry;
    private volatile CodeStatus status = CodeStatus.ACTIVE;
    private final AtomicInteger attempts = new AtomicInteger(0);

    public AccessCode(String codeId, String lockerId, String reservationId, CodeType type,
                      String codeHash, String salt, Instant expiry) {
        this.codeId = codeId;
        this.lockerId = lockerId;
        this.reservationId = reservationId;
        this.type = type;
        this.codeHash = codeHash;
        this.salt = salt;
        this.expiry = expiry;
    }

    /** Validate a presented plaintext code; single-use, lockout after MAX_ATTEMPTS. */
    public synchronized boolean validate(String plaintext) {
        if (status == CodeStatus.USED) {
            throw new InvalidCodeException("Code already used");
        }
        if (status == CodeStatus.LOCKED) {
            throw new InvalidCodeException("Code locked (too many attempts)");
        }
        if (Instant.now().isAfter(expiry)) {
            status = CodeStatus.EXPIRED;
            throw new InvalidCodeException("Code expired");
        }

        boolean ok = HashUtil.hash(plaintext, salt).equals(codeHash);
        if (!ok) {
            if (attempts.incrementAndGet() >= MAX_ATTEMPTS) {
                status = CodeStatus.LOCKED;
            }
            return false;
        }
        status = CodeStatus.USED;
        return true;
    }

    public String getCodeId() { return codeId; }
    public String getLockerId() { return lockerId; }
    public String getReservationId() { return reservationId; }
    public CodeType getType() { return type; }
    public CodeStatus getStatus() { return status; }
}
