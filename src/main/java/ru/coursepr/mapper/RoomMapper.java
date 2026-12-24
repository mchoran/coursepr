package ru.coursepr.mapper;

import org.springframework.stereotype.Component;
import ru.coursepr.domain.Room;
import ru.coursepr.dto.RoomRequest;
import ru.coursepr.dto.RoomResponse;

@Component
public class RoomMapper {

    public Room toEntity(RoomRequest request) {
        Room room = new Room();
        apply(room, request);
        return room;
    }

    public void apply(Room room, RoomRequest request) {
        room.setName(request.name().trim());
        room.setLocation(request.location().trim());
        room.setCapacity(request.capacity());
        room.setDescription(request.description() == null ? null : request.description().trim());
        room.setHasProjector(Boolean.TRUE.equals(request.hasProjector()));
        room.setHasWhiteboard(Boolean.TRUE.equals(request.hasWhiteboard()));
        room.setHasVideoConference(Boolean.TRUE.equals(request.hasVideoConference()));
        room.setActive(request.active() == null || request.active());
    }

    public RoomResponse toResponse(Room room) {
        return new RoomResponse(
                room.getId(),
                room.getName(),
                room.getLocation(),
                room.getCapacity(),
                room.getDescription(),
                room.isHasProjector(),
                room.isHasWhiteboard(),
                room.isHasVideoConference(),
                room.isActive()
        );
    }
}
