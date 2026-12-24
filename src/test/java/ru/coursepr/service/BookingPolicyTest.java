package ru.coursepr.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.coursepr.domain.Room;
import ru.coursepr.exception.BusinessException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingPolicyTest {

    private static final Instant NOW = Instant.parse("2026-12-24T09:00:00Z");
    private BookingPolicy policy;
    private Room room;

    @BeforeEach
    void setUp() {
        policy = new BookingPolicy(Clock.fixed(NOW, ZoneOffset.UTC));
        room = activeRoom(8);
    }

    @Test
    void validBookingPasses() {
        TimeRange range = range("2026-12-25T10:00:00", "2026-12-25T11:00:00");

        assertDoesNotThrow(() -> policy.validate(room, 6, range));
    }

    @Test
    void inactiveRoomIsRejected() {
        room.setActive(false);
        TimeRange range = range("2026-12-25T10:00:00", "2026-12-25T11:00:00");

        BusinessException ex = assertThrows(BusinessException.class, () -> policy.validate(room, 4, range));
        assertEquals("Нельзя бронировать неактивную переговорную", ex.getMessage());
    }

    @Test
    void attendeesAboveCapacityAreRejected() {
        TimeRange range = range("2026-12-25T10:00:00", "2026-12-25T11:00:00");

        BusinessException ex = assertThrows(BusinessException.class, () -> policy.validate(room, 9, range));
        assertEquals("Число участников превышает вместимость переговорной", ex.getMessage());
    }

    @Test
    void unorderedRangeIsRejected() {
        TimeRange range = range("2026-12-25T11:00:00", "2026-12-25T10:00:00");

        BusinessException ex = assertThrows(BusinessException.class, () -> policy.validate(room, 2, range));
        assertEquals("Время окончания должно быть позже времени начала", ex.getMessage());
    }

    @Test
    void pastStartIsRejected() {
        TimeRange range = range("2026-12-24T08:00:00", "2026-12-24T09:30:00");

        BusinessException ex = assertThrows(BusinessException.class, () -> policy.validate(room, 2, range));
        assertEquals("Нельзя создать бронирование в прошлом", ex.getMessage());
    }

    @Test
    void tooShortDurationIsRejected() {
        TimeRange range = range("2026-12-25T10:00:00", "2026-12-25T10:10:00");

        BusinessException ex = assertThrows(BusinessException.class, () -> policy.validate(room, 2, range));
        assertEquals("Минимальная длительность бронирования — 15 минут", ex.getMessage());
    }

    @Test
    void tooLongDurationIsRejected() {
        TimeRange range = range("2026-12-25T10:00:00", "2026-12-25T18:30:00");

        BusinessException ex = assertThrows(BusinessException.class, () -> policy.validate(room, 2, range));
        assertEquals("Максимальная длительность бронирования — 8 часов", ex.getMessage());
    }

    @Test
    void boundaryDurationsAreAccepted() {
        assertDoesNotThrow(() -> policy.validate(room, 8, range("2026-12-25T10:00:00", "2026-12-25T10:15:00")));
        assertDoesNotThrow(() -> policy.validate(room, 8, range("2026-12-25T10:00:00", "2026-12-25T18:00:00")));
    }

    private static Room activeRoom(int capacity) {
        Room room = new Room();
        room.setId(1L);
        room.setName("Альфа");
        room.setLocation("3 этаж");
        room.setCapacity(capacity);
        room.setActive(true);
        return room;
    }

    private static TimeRange range(String start, String end) {
        return new TimeRange(LocalDateTime.parse(start), LocalDateTime.parse(end));
    }
}
