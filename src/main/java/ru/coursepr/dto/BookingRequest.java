package ru.coursepr.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Schema(description = "Данные для создания или переноса бронирования")
public record BookingRequest(
        @NotNull
        @Schema(example = "1")
        Long roomId,

        @NotBlank
        @Size(max = 200)
        @Schema(example = "Планирование спринта")
        String title,

        @NotBlank
        @Size(max = 120)
        @Schema(example = "Иван Петров")
        String organizerName,

        @NotBlank
        @Email
        @Size(max = 180)
        @Schema(example = "ivan.petrov@example.com")
        String organizerEmail,

        @NotNull
        @Min(1)
        @Schema(example = "6")
        Integer attendeesCount,

        @NotNull
        @Schema(example = "2026-12-25T10:00:00")
        LocalDateTime startTime,

        @NotNull
        @Schema(example = "2026-12-25T11:00:00")
        LocalDateTime endTime
) {
}
