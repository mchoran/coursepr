package ru.coursepr.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.coursepr.domain.BookingStatus;

import java.time.LocalDateTime;

@Schema(description = "Бронирование переговорной")
public record BookingResponse(
        Long id,
        Long roomId,
        String roomName,
        String title,
        String organizerName,
        String organizerEmail,
        int attendeesCount,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BookingStatus status,
        LocalDateTime createdAt
) {
}
