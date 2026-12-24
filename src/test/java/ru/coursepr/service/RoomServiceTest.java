package ru.coursepr.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;
    @Mock
    private BookingRepository bookingRepository;

    private RoomService roomService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-24T09:00:00Z"), ZoneOffset.UTC);
        roomService = new RoomService(roomRepository, bookingRepository, new RoomMapper(), clock);
    }

    @Test
    void findAllReturnsOnlyActiveWhenRequested() {
        when(roomRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(room(1L, "Альфа", true, 8)));

        List<RoomResponse> result = roomService.findAll(true);

        assertEquals(1, result.size());
        assertEquals("Альфа", result.getFirst().name());
        verify(roomRepository, never()).findAllByOrderByNameAsc();
    }

    @Test
    void findAllReturnsEveryRoomByDefault() {
        when(roomRepository.findAllByOrderByNameAsc()).thenReturn(List.of(
                room(1L, "Альфа", true, 8),
                room(2L, "Бета", false, 16)
        ));

        assertEquals(2, roomService.findAll(false).size());
    }

    @Test
    void findByIdReturnsMappedRoom() {
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room(1L, "Альфа", true, 8)));

        assertEquals("Альфа", roomService.findById(1L).name());
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(roomRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> roomService.findById(99L));
    }

    @Test
    void createSavesUniqueRoom() {
        RoomRequest request = request("Дельта");
        when(roomRepository.existsByNameIgnoreCase("Дельта")).thenReturn(false);
        when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> {
            Room room = invocation.getArgument(0);
            room.setId(10L);
            return room;
        });

        RoomResponse created = roomService.create(request);

        assertEquals(10L, created.id());
        assertEquals("Дельта", created.name());
    }

    @Test
    void createRejectsDuplicateName() {
        when(roomRepository.existsByNameIgnoreCase("Дельта")).thenReturn(true);

        assertThrows(ConflictException.class, () -> roomService.create(request("Дельта")));
        verify(roomRepository, never()).save(any());
    }

    @Test
    void updateChangesExistingRoom() {
        Room existing = room(1L, "Альфа", true, 8);
        when(roomRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(roomRepository.existsByNameIgnoreCaseAndIdNot("Альфа 2", 1L)).thenReturn(false);

        RoomResponse updated = roomService.update(1L, new RoomRequest(
                "Альфа 2", "новый адрес", 12, "desc", true, false, true, true
        ));

        assertEquals("Альфа 2", updated.name());
        assertEquals(12, updated.capacity());
        assertEquals("новый адрес", updated.location());
    }

    @Test
    void updateRejectsDuplicateName() {
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room(1L, "Альфа", true, 8)));
        when(roomRepository.existsByNameIgnoreCaseAndIdNot("Бета", 1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> roomService.update(1L, request("Бета")));
    }

    @Test
    void deactivateMarksRoomInactive() {
        Room existing = room(1L, "Альфа", true, 8);
        when(roomRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(bookingRepository.existsByRoomIdAndStatusAndEndTimeAfter(
                1L, BookingStatus.CONFIRMED, LocalDateTime.of(2026, 12, 24, 9, 0)
        )).thenReturn(false);

        roomService.deactivate(1L);

        assertFalse(existing.isActive());
    }

    @Test
    void deactivateRejectsRoomWithFutureBookings() {
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room(1L, "Альфа", true, 8)));
        when(bookingRepository.existsByRoomIdAndStatusAndEndTimeAfter(
                1L, BookingStatus.CONFIRMED, LocalDateTime.of(2026, 12, 24, 9, 0)
        )).thenReturn(true);

        assertThrows(BusinessException.class, () -> roomService.deactivate(1L));
    }

    @Test
    void findAvailableFiltersCapacityAndOverlaps() {
        Room small = room(1L, "Гамма", true, 4);
        Room large = room(2L, "Бета", true, 16);
        Room busy = room(3L, "Альфа", true, 8);
        when(roomRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(busy, large, small));
        LocalDateTime from = LocalDateTime.of(2027, 1, 15, 10, 0);
        LocalDateTime to = LocalDateTime.of(2027, 1, 15, 11, 0);
        when(bookingRepository.existsOverlap(3L, from, to, false, -1L)).thenReturn(true);
        when(bookingRepository.existsOverlap(2L, from, to, false, -1L)).thenReturn(false);

        List<RoomResponse> available = roomService.findAvailable(from, to, 8);

        assertEquals(1, available.size());
        assertEquals("Бета", available.getFirst().name());
    }

    @Test
    void findAvailableRejectsInvalidInterval() {
        LocalDateTime from = LocalDateTime.of(2027, 1, 15, 11, 0);
        LocalDateTime to = LocalDateTime.of(2027, 1, 15, 10, 0);

        assertThrows(BusinessException.class, () -> roomService.findAvailable(from, to, 1));
    }

    private static Room room(Long id, String name, boolean active, int capacity) {
        Room room = new Room();
        room.setId(id);
        room.setName(name);
        room.setLocation("этаж");
        room.setCapacity(capacity);
        room.setActive(active);
        return room;
    }

    private static RoomRequest request(String name) {
        return new RoomRequest(name, "2 этаж", 10, "desc", true, true, false, true);
    }
}
