package com.amazon.locker.service;

import com.amazon.locker.domain.LockerLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Registers locations and finds nearby ones (geospatial search, simplified). */
public class LocationSearchService {

    private final Map<String, LockerLocation> locations = new ConcurrentHashMap<>();

    public void register(LockerLocation location) {
        locations.put(location.getId(), location);
    }

    public LockerLocation get(String id) {
        return locations.get(id);
    }

    public List<LockerLocation> nearby(double lat, double lng, int limit) {
        List<LockerLocation> all = new ArrayList<>(locations.values());
        all.sort(Comparator.comparingDouble(l -> l.distanceTo(lat, lng)));
        return all.subList(0, Math.min(limit, all.size()));
    }
}
