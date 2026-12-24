package ru.coursepr.service;

import org.springframework.stereotype.Component;
import ru.coursepr.domain.Room;
import ru.coursepr.exception.BusinessException;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class BookingPolicy {

    public static final Duration MIN_DURATION = Duration.ofMinutes(15);
    public static final Duration MAX_DURATION = Duration.ofHours(8);

    private final Clock clock;

    public BookingPolicy(Clock clock) {
        this.clock = clock;
    }

    public void validate(Room room, int attendeesCount, TimeRange range) {
        if (!room.isActive()) {
            throw new BusinessException("Нельзя бронировать неактивную переговорную");
        }
        if (attendeesCount > room.getCapacity()) {
            throw new BusinessException("Число участников превышает вместимость переговорной");
        }
        if (!range.isOrdered()) {
            throw new BusinessException("Время окончания должно быть позже времени начала");
        }
        if (range.isInThePast(LocalDateTime.now(clock))) {
            throw new BusinessException("Нельзя создать бронирование в прошлом");
        }
        Duration duration = range.duration();
        if (duration.compareTo(MIN_DURATION) < 0) {
            throw new BusinessException("Минимальная длительность бронирования — 15 минут");
        }
        if (duration.compareTo(MAX_DURATION) > 0) {
            throw new BusinessException("Максимальная длительность бронирования — 8 часов");
        }
    }
}
