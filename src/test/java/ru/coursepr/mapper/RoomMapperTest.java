package ru.coursepr.mapper;

import org.junit.jupiter.api.Test;
import ru.coursepr.domain.Room;
import ru.coursepr.dto.RoomRequest;
import ru.coursepr.dto.RoomResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomMapperTest {

    private final RoomMapper mapper = new RoomMapper();

    @Test
    void toEntityTrimsFieldsAndAppliesDefaults() {
        RoomRequest request = new RoomRequest(
                "  Дельта  ",
                "  2 этаж  ",
                10,
                "  описание  ",
                null,
                true,
                null,
                null
        );

        Room room = mapper.toEntity(request);

        assertEquals("Дельта", room.getName());
        assertEquals("2 этаж", room.getLocation());
        assertEquals(10, room.getCapacity());
        assertEquals("описание", room.getDescription());
        assertFalse(room.isHasProjector());
        assertTrue(room.isHasWhiteboard());
        assertFalse(room.isHasVideoConference());
        assertTrue(room.isActive());
    }

    @Test
    void applyCanDeactivateRoomAndKeepNullDescription() {
        Room room = mapper.toEntity(new RoomRequest("A", "B", 4, "old", true, true, true, true));
        mapper.apply(room, new RoomRequest("A2", "B2", 6, null, false, false, true, false));

        assertEquals("A2", room.getName());
        assertEquals("B2", room.getLocation());
        assertEquals(6, room.getCapacity());
        assertNull(room.getDescription());
        assertFalse(room.isHasProjector());
        assertFalse(room.isHasWhiteboard());
        assertTrue(room.isHasVideoConference());
        assertFalse(room.isActive());
    }

    @Test
    void toResponseCopiesAllFields() {
        Room room = new Room();
        room.setId(5L);
        room.setName("Бета");
        room.setLocation("4 этаж");
        room.setCapacity(16);
        room.setDescription("видеосвязь");
        room.setHasProjector(true);
        room.setHasWhiteboard(true);
        room.setHasVideoConference(true);
        room.setActive(true);

        RoomResponse response = mapper.toResponse(room);

        assertEquals(5L, response.id());
        assertEquals("Бета", response.name());
        assertEquals("4 этаж", response.location());
        assertEquals(16, response.capacity());
        assertEquals("видеосвязь", response.description());
        assertTrue(response.hasProjector());
        assertTrue(response.hasWhiteboard());
        assertTrue(response.hasVideoConference());
        assertTrue(response.active());
    }
}
