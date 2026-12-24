package ru.coursepr.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

public final class TimeRange {

    private final LocalDateTime start;
    private final LocalDateTime end;

    public TimeRange(LocalDateTime start, LocalDateTime end) {
        this.start = Objects.requireNonNull(start, "start");
        this.end = Objects.requireNonNull(end, "end");
    }

    public LocalDateTime start() {
        return start;
    }

    public LocalDateTime end() {
        return end;
    }

    public boolean isOrdered() {
        return start.isBefore(end);
    }

    public Duration duration() {
        return Duration.between(start, end);
    }

    public boolean overlaps(TimeRange other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    public boolean isInThePast(LocalDateTime now) {
        return !start.isAfter(now);
    }
}
