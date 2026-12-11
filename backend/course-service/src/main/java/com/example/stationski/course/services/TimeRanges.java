package com.example.stationski.course.services;

import java.time.LocalDateTime;

/** Intervalles semi-ouverts [début, fin[ : deux cours adjacents ne se chevauchent pas. */
final class TimeRanges {
    private TimeRanges() { }

    static boolean overlaps(LocalDateTime start, LocalDateTime end, LocalDateTime otherStart, LocalDateTime otherEnd) {
        return start.isBefore(otherEnd) && otherStart.isBefore(end);
    }
}
