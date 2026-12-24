package ru.coursepr.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Переговорная комната")
public record RoomResponse(
        Long id,
        String name,
        String location,
        int capacity,
        String description,
        boolean hasProjector,
        boolean hasWhiteboard,
        boolean hasVideoConference,
        boolean active
) {
}
