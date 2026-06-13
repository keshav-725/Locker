package com.amazon.locker.domain;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** A physical site holding many lockers, with coordinates for geospatial search. */
public class LockerLocation {

    private final String id;
    private final double lat;
    private final double lng;
    private final String address;
    private final List<Locker> lockers = new CopyOnWriteArrayList<>();

    public LockerLocation(String id, double lat, double lng, String address) {
        this.id = id;
        this.lat = lat;
        this.lng = lng;
        this.address = address;
    }

    public String getId() { return id; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }
    public String getAddress() { return address; }
    public List<Locker> getLockers() { return lockers; }

    public void addLocker(Locker locker) { lockers.add(locker); }

    /** Simplified planar distance; production would use haversine / geohash / S2. */
    public double distanceTo(double qLat, double qLng) {
        double dx = lat - qLat;
        double dy = lng - qLng;
        return Math.sqrt(dx * dx + dy * dy);
    }
}
