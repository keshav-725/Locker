package com.amazon.locker.enums;

/** Package/locker sizes, ranked for best-fit allocation. */
public enum LockerSize {
    S(1), M(2), L(3), XL(4);

    private final int rank;

    LockerSize(int rank) { this.rank = rank; }

    public int getRank() { return rank; }

    /** True if this locker can hold a package of the given size. */
    public boolean fits(LockerSize pkg) { return this.rank >= pkg.rank; }
}
