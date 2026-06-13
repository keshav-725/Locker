package com.amazon.locker.service;

import com.amazon.locker.code.AccessCode;
import com.amazon.locker.code.HashUtil;
import com.amazon.locker.enums.CodeType;
import com.amazon.locker.exception.InvalidCodeException;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Generates, validates, and invalidates access codes; keeps one active code per locker. */
public class CodeService {

    private static final SecureRandom RNG = new SecureRandom();

    private final Map<String, AccessCode> byLocker = new ConcurrentHashMap<>();
    private final long ttlSeconds;

    public CodeService(long ttlSeconds) {
        this.ttlSeconds = ttlSeconds;
    }

    /** Returns the plaintext code to the caller ONCE; stores only its salted hash. */
    public String generate(String lockerId, String reservationId, CodeType type) {
        String plaintext = String.format("%06d", RNG.nextInt(1_000_000));
        String salt = Long.toHexString(RNG.nextLong());
        AccessCode code = new AccessCode(
                UUID.randomUUID().toString(), lockerId, reservationId, type,
                HashUtil.hash(plaintext, salt), salt,
                Instant.now().plusSeconds(ttlSeconds));
        byLocker.put(lockerId, code);
        return plaintext;
    }

    /** Validate a presented code; returns the reservationId on success. */
    public String validate(String lockerId, String plaintext) {
        AccessCode code = byLocker.get(lockerId);
        if (code == null) {
            throw new InvalidCodeException("No active code for locker " + lockerId);
        }
        if (!code.validate(plaintext)) {
            throw new InvalidCodeException("Incorrect code");
        }
        return code.getReservationId();
    }

    public void invalidate(String lockerId) {
        byLocker.remove(lockerId);
    }
}
