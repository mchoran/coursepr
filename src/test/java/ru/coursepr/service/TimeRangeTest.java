package ru.coursepr.service;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeRangeTest {

    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 15, 10, 0);
    private static final LocalDateTime END = LocalDateTime.of(2027, 1, 15, 11, 0);

    @Test
    void orderedRangeHasPositiveDuration() {
        TimeRange range = new TimeRange(START, END);

        assertTrue(range.isOrdered());
        assertEquals(Duration.ofHours(1), range.duration());
        assertEquals(START, range.start());
        assertEquals(END, range.end());
    }

    @Test
    void reverseRangeIsNotOrdered() {
        TimeRange range = new TimeRange(END, START);

        assertFalse(range.isOrdered());
    }

    @Test
    void overlappingRangesAreDetected() {
        TimeRange first = new TimeRange(START, END);
        TimeRange second = new TimeRange(START.plusMinutes(30), END.plusMinutes(30));

        assertTrue(first.overlaps(second));
        assertTrue(second.overlaps(first));
    }

    @Test
    void adjacentRangesDoNotOverlap() {
        TimeRange first = new TimeRange(START, END);
        TimeRange second = new TimeRange(END, END.plusHours(1));

        assertFalse(first.overlaps(second));
        assertFalse(second.overlaps(first));
    }

    @Test
    void disjointRangesDoNotOverlap() {
        TimeRange first = new TimeRange(START, END);
        TimeRange second = new TimeRange(END.plusHours(2), END.plusHours(3));

        assertFalse(first.overlaps(second));
    }

    @Test
    void startEqualToNowIsTreatedAsPast() {
        TimeRange range = new TimeRange(START, END);

        assertTrue(range.isInThePast(START));
        assertTrue(range.isInThePast(START.plusMinutes(1)));
        assertFalse(range.isInThePast(START.minusMinutes(1)));
    }

    @Test
    void nullBoundsAreRejected() {
        assertThrows(NullPointerException.class, () -> new TimeRange(null, END));
        assertThrows(NullPointerException.class, () -> new TimeRange(START, null));
    }
}
