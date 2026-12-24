package ru.coursepr.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class BookingService {

    private final BookingRepository bookingRepository;
    private final RoomService roomService;
    private final BookingMapper bookingMapper;
    private final BookingPolicy bookingPolicy;
    private final Clock clock;

    public BookingService(
            BookingRepository bookingRepository,
            RoomService roomService,
            BookingMapper bookingMapper,
            BookingPolicy bookingPolicy,
            Clock clock
    ) {
        this.bookingRepository = bookingRepository;
        this.roomService = roomService;
        this.bookingMapper = bookingMapper;
        this.bookingPolicy = bookingPolicy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> search(Long roomId, BookingStatus status, LocalDateTime from, LocalDateTime to) {
        return bookingRepository.search(
                        roomId != null,
                        roomId == null ? -1L : roomId,
                        status != null,
                        status == null ? BookingStatus.CONFIRMED : status,
                        from != null,
                        from == null ? LocalDateTime.of(1970, 1, 1, 0, 0) : from,
                        to != null,
                        to == null ? LocalDateTime.of(9999, 12, 31, 23, 59) : to
                ).stream()
                .map(bookingMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse findById(Long id) {
        return bookingMapper.toResponse(getBooking(id));
    }

    public BookingResponse create(BookingRequest request) {
        Room room = roomService.getRoom(request.roomId());
        TimeRange range = new TimeRange(request.startTime(), request.endTime());
        bookingPolicy.validate(room, request.attendeesCount(), range);
        ensureNoOverlap(room.getId(), range, null);

        Booking booking = new Booking();
        fill(booking, room, request);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setCreatedAt(LocalDateTime.now(clock));
        return bookingMapper.toResponse(bookingRepository.save(booking));
    }

    public BookingResponse reschedule(Long id, BookingRequest request) {
        Booking booking = getBooking(id);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessException("Нельзя изменить отменённое бронирование");
        }
        Room room = roomService.getRoom(request.roomId());
        TimeRange range = new TimeRange(request.startTime(), request.endTime());
        bookingPolicy.validate(room, request.attendeesCount(), range);
        ensureNoOverlap(room.getId(), range, booking.getId());
        fill(booking, room, request);
        return bookingMapper.toResponse(booking);
    }

    public BookingResponse cancel(Long id) {
        Booking booking = getBooking(id);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessException("Бронирование уже отменено");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        return bookingMapper.toResponse(booking);
    }

    private void fill(Booking booking, Room room, BookingRequest request) {
        booking.setRoom(room);
        booking.setTitle(request.title().trim());
        booking.setOrganizerName(request.organizerName().trim());
        booking.setOrganizerEmail(request.organizerEmail().trim());
        booking.setAttendeesCount(request.attendeesCount());
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
    }

    private void ensureNoOverlap(Long roomId, TimeRange range, Long excludeId) {
        if (bookingRepository.existsOverlap(
                roomId,
                range.start(),
                range.end(),
                excludeId != null,
                excludeId == null ? -1L : excludeId
        )) {
            throw new ConflictException("Переговорная уже занята в выбранный интервал");
        }
    }

    private Booking getBooking(Long id) {
        return bookingRepository.findByIdWithRoom(id)
                .orElseThrow(() -> new NotFoundException("Бронирование не найдено: " + id));
    }
}
