# Amazon Locker — Low Level Design (Java)

A modular, in-memory implementation of an Amazon Locker pickup/drop-off system.
Demonstrates clean OOP design, concurrency-safe state transitions, the Strategy
pattern for allocation, and secure single-use access codes.

## Module layout

```
src/main/java/com/amazon/locker/
├── Application.java          # runnable demo wiring everything together
├── enums/                    # LockerSize, LockerState, ReservationStatus, CodeType, CodeStatus
├── domain/                   # Locker, LockerLocation (core physical entities)
├── model/                    # Reservation (transactional record)
├── code/                     # AccessCode, HashUtil (salted-hash, TTL, lockout)
├── strategy/                 # AllocationStrategy + BestFitStrategy
├── service/                  # LockerService (facade), ReservationService, CodeService,
│                             #   LocationSearchService, NotificationService, AuditLog
└── exception/                # domain exceptions
```

## Design highlights

| Concern | How it's handled |
|---|---|
| No double-booking | `Locker.tryReserve()` guarded by a `ReentrantLock`; only transitions from EMPTY. Strategy retries the next candidate on a lost race. |
| Best-fit allocation | `BestFitStrategy` picks the smallest fitting locker, escalating to larger sizes. Swap in other strategies via the `AllocationStrategy` interface. |
| Secure codes | `AccessCode` stores only a salted SHA-256 hash. Single-use, 72h TTL, 5-attempt lockout. |
| Idempotency | `ReservationService.reserve()` is keyed by orderId; code generation keyed by reservationId. |
| Expiry / reclamation | `LockerService.reclaimExpired()` frees deposited-but-unclaimed lockers and notifies the customer. |
| Auditability | Every operation flows through `AuditLog`. |

## Flow

1. `createReservationAndDropCode` → reserve a locker, issue a DROP code to the agent.
2. `deposit` → agent validates DROP code, package goes in, customer gets a PICKUP code.
3. `pickup` → customer validates PICKUP code, locker opens and frees.
4. `reclaimExpired` → scheduled job reclaims abandoned lockers.

## Build & run

Plain JDK (no Maven needed):

```bash
./build.sh
```

Or with Maven:

```bash
mvn package
java -jar target/locker-system-1.0.0.jar
```

Requires JDK 17+.

## Extension points (interview talking points)

- Persistence: replace in-memory maps with a repository layer (RDBMS for durable
  reservation/locker state, Redis for active-code lookup at the edge).
- Geospatial: replace planar `distanceTo` with geohash / S2 / PostGIS.
- Hardware: `Locker.open()` becomes an async, idempotent IoT command with retries
  and heartbeat-based reconciliation.
- Strategy: add `NearestLockerStrategy`, `LoadBalancingStrategy`, etc.
