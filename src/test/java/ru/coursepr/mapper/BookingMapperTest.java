package ru.coursepr.mapper;

import org.junit.jupiter.api.Test;
import ru.coursepr.domain.Booking;
import ru.coursepr.domain.BookingStatus;
import ru.coursepr.domain.Room;
import ru.coursepr.dto.BookingResponse;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookingMapperTest {

    private final BookingMapper mapper = new BookingMapper();

    @Test
    void toResponseCopiesBookingAndRoomFields() {
        Room room = new Room();
        room.setId(2L);
        room.setName("Бета");

        Booking booking = new Booking();
        booking.setId(11L);
        booking.setRoom(room);
        booking.setTitle("Demo");
        booking.setOrganizerName("Анна");
        booking.setOrganizerEmail("anna@example.com");
        booking.setAttendeesCount(5);
        booking.setStartTime(LocalDateTime.of(2027, 1, 15, 10, 0));
        booking.setEndTime(LocalDateTime.of(2027, 1, 15, 11, 0));
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setCreatedAt(LocalDateTime.of(2026, 12, 24, 12, 0));

        BookingResponse response = mapper.toResponse(booking);

        assertEquals(11L, response.id());
        assertEquals(2L, response.roomId());
        assertEquals("Бета", response.roomName());
        assertEquals("Demo", response.title());
        assertEquals("Анна", response.organizerName());
        assertEquals("anna@example.com", response.organizerEmail());
        assertEquals(5, response.attendeesCount());
        assertEquals(BookingStatus.CONFIRMED, response.status());
        assertEquals(LocalDateTime.of(2026, 12, 24, 12, 0), response.createdAt());
    }
}
