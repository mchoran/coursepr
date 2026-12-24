package ru.coursepr.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.coursepr.domain.Booking;
import ru.coursepr.domain.BookingStatus;
import ru.coursepr.domain.Room;
import ru.coursepr.dto.BookingRequest;
import ru.coursepr.dto.BookingResponse;
import ru.coursepr.exception.BusinessException;
import ru.coursepr.exception.ConflictException;
import ru.coursepr.exception.NotFoundException;
import ru.coursepr.mapper.BookingMapper;
import ru.coursepr.repository.BookingRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RoomService roomService;

    private BookingService bookingService;
    private Room room;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-24T09:00:00Z"), ZoneOffset.UTC);
        BookingPolicy policy = new BookingPolicy(clock);
        bookingService = new BookingService(bookingRepository, roomService, new BookingMapper(), policy, clock);
        room = new Room();
        room.setId(1L);
        room.setName("Альфа");
        room.setCapacity(8);
        room.setActive(true);
    }

    @Test
    void searchMapsRepositoryResults() {
        Booking booking = confirmedBooking(5L);
        when(bookingRepository.search(
                true, 1L, true, BookingStatus.CONFIRMED, false, LocalDateTime.of(1970, 1, 1, 0, 0), false, LocalDateTime.of(9999, 12, 31, 23, 59)
        )).thenReturn(List.of(booking));

        List<BookingResponse> result = bookingService.search(1L, BookingStatus.CONFIRMED, null, null);

        assertEquals(1, result.size());
        assertEquals(5L, result.getFirst().id());
    }

    @Test
    void findByIdReturnsBooking() {
        when(bookingRepository.findByIdWithRoom(5L)).thenReturn(Optional.of(confirmedBooking(5L)));

        assertEquals("Планёрка", bookingService.findById(5L).title());
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(bookingRepository.findByIdWithRoom(5L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> bookingService.findById(5L));
    }

    @Test
    void createPersistsConfirmedBooking() {
        BookingRequest request = request();
        when(roomService.getRoom(1L)).thenReturn(room);
        when(bookingRepository.existsOverlap(1L, request.startTime(), request.endTime(), false, -1L)).thenReturn(false);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(20L);
            return booking;
        });

        BookingResponse created = bookingService.create(request);

        assertEquals(20L, created.id());
        assertEquals(BookingStatus.CONFIRMED, created.status());
        assertEquals(LocalDateTime.of(2026, 12, 24, 9, 0), created.createdAt());
        assertEquals("Альфа", created.roomName());
    }

    @Test
    void createRejectsOverlap() {
        BookingRequest request = request();
        when(roomService.getRoom(1L)).thenReturn(room);
        when(bookingRepository.existsOverlap(1L, request.startTime(), request.endTime(), false, -1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> bookingService.create(request));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rescheduleUpdatesConfirmedBooking() {
        Booking booking = confirmedBooking(7L);
        BookingRequest request = new BookingRequest(
                1L, "Новая тема", "Иван", "ivan@example.com", 4,
                LocalDateTime.of(2027, 1, 16, 12, 0),
                LocalDateTime.of(2027, 1, 16, 13, 0)
        );
        when(bookingRepository.findByIdWithRoom(7L)).thenReturn(Optional.of(booking));
        when(roomService.getRoom(1L)).thenReturn(room);
        when(bookingRepository.existsOverlap(1L, request.startTime(), request.endTime(), true, 7L)).thenReturn(false);

        BookingResponse updated = bookingService.reschedule(7L, request);

        assertEquals("Новая тема", updated.title());
        assertEquals(LocalDateTime.of(2027, 1, 16, 12, 0), updated.startTime());
    }

    @Test
    void rescheduleRejectsCancelledBooking() {
        Booking booking = confirmedBooking(7L);
        booking.setStatus(BookingStatus.CANCELLED);
        when(bookingRepository.findByIdWithRoom(7L)).thenReturn(Optional.of(booking));

        assertThrows(BusinessException.class, () -> bookingService.reschedule(7L, request()));
    }

    @Test
    void cancelMarksBookingCancelled() {
        Booking booking = confirmedBooking(7L);
        when(bookingRepository.findByIdWithRoom(7L)).thenReturn(Optional.of(booking));

        BookingResponse cancelled = bookingService.cancel(7L);

        assertEquals(BookingStatus.CANCELLED, cancelled.status());
    }

    @Test
    void cancelRejectsAlreadyCancelledBooking() {
        Booking booking = confirmedBooking(7L);
        booking.setStatus(BookingStatus.CANCELLED);
        when(bookingRepository.findByIdWithRoom(7L)).thenReturn(Optional.of(booking));

        assertThrows(BusinessException.class, () -> bookingService.cancel(7L));
    }

    private Booking confirmedBooking(Long id) {
        Booking booking = new Booking();
        booking.setId(id);
        booking.setRoom(room);
        booking.setTitle("Планёрка");
        booking.setOrganizerName("Иван");
        booking.setOrganizerEmail("ivan@example.com");
        booking.setAttendeesCount(4);
        booking.setStartTime(LocalDateTime.of(2027, 1, 15, 10, 0));
        booking.setEndTime(LocalDateTime.of(2027, 1, 15, 11, 0));
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setCreatedAt(LocalDateTime.of(2026, 12, 24, 9, 0));
        return booking;
    }

    private static BookingRequest request() {
        return new BookingRequest(
                1L,
                "  Планёрка  ",
                " Иван ",
                "ivan@example.com",
                4,
                LocalDateTime.of(2027, 1, 15, 10, 0),
                LocalDateTime.of(2027, 1, 15, 11, 0)
        );
    }
}
