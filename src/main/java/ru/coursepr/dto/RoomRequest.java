package ru.coursepr.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Данные для создания или обновления переговорной")
public record RoomRequest(
        @NotBlank
        @Size(max = 120)
        @Schema(example = "Дельта")
        String name,

        @NotBlank
        @Size(max = 200)
        @Schema(example = "2 этаж, крыло C")
        String location,

        @NotNull
        @Min(1)
        @Schema(example = "10")
        Integer capacity,

        @Size(max = 1000)
        @Schema(example = "Переговорная с проектором")
        String description,

        @Schema(example = "true")
        Boolean hasProjector,

        @Schema(example = "true")
        Boolean hasWhiteboard,

        @Schema(example = "false")
        Boolean hasVideoConference,

        @Schema(example = "true")
        Boolean active
) {
}
