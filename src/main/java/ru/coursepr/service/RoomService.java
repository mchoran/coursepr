package ru.coursepr.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.coursepr.domain.BookingStatus;
import ru.coursepr.domain.Room;
import ru.coursepr.dto.RoomRequest;
import ru.coursepr.dto.RoomResponse;
import ru.coursepr.exception.BusinessException;
import ru.coursepr.exception.ConflictException;
import ru.coursepr.exception.NotFoundException;
import ru.coursepr.mapper.RoomMapper;
import ru.coursepr.repository.BookingRepository;
import ru.coursepr.repository.RoomRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class RoomService {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final RoomMapper roomMapper;
    private final Clock clock;

    public RoomService(
            RoomRepository roomRepository,
            BookingRepository bookingRepository,
            RoomMapper roomMapper,
            Clock clock
    ) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.roomMapper = roomMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findAll(boolean onlyActive) {
        List<Room> rooms = onlyActive
                ? roomRepository.findByActiveTrueOrderByNameAsc()
                : roomRepository.findAllByOrderByNameAsc();
        return rooms.stream().map(roomMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse findById(Long id) {
        return roomMapper.toResponse(getRoom(id));
    }

    public RoomResponse create(RoomRequest request) {
        if (roomRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ConflictException("Переговорная с таким названием уже существует");
        }
        Room saved = roomRepository.save(roomMapper.toEntity(request));
        return roomMapper.toResponse(saved);
    }

    public RoomResponse update(Long id, RoomRequest request) {
        Room room = getRoom(id);
        if (roomRepository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new ConflictException("Переговорная с таким названием уже существует");
        }
        roomMapper.apply(room, request);
        return roomMapper.toResponse(room);
    }

    public void deactivate(Long id) {
        Room room = getRoom(id);
        if (bookingRepository.existsByRoomIdAndStatusAndEndTimeAfter(
                id, BookingStatus.CONFIRMED, LocalDateTime.now(clock))) {
            throw new BusinessException("Нельзя деактивировать переговорную с будущими бронированиями");
        }
        room.setActive(false);
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findAvailable(LocalDateTime from, LocalDateTime to, Integer minCapacity) {
        TimeRange range = new TimeRange(from, to);
        if (!range.isOrdered()) {
            throw new BusinessException("Время окончания должно быть позже времени начала");
        }
        int capacity = minCapacity == null ? 1 : minCapacity;
        return roomRepository.findByActiveTrueOrderByNameAsc().stream()
                .filter(room -> room.getCapacity() >= capacity)
                .filter(room -> !bookingRepository.existsOverlap(room.getId(), from, to, false, -1L))
                .map(roomMapper::toResponse)
                .toList();
    }

    public Room getRoom(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Переговорная не найдена: " + id));
    }
}
