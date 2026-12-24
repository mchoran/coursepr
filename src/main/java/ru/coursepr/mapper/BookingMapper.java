package ru.coursepr.mapper;

import org.springframework.stereotype.Component;
import ru.coursepr.domain.Booking;
import ru.coursepr.dto.BookingResponse;

@Component
public class BookingMapper {

    public BookingResponse toResponse(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getRoom().getId(),
                booking.getRoom().getName(),
                booking.getTitle(),
                booking.getOrganizerName(),
                booking.getOrganizerEmail(),
                booking.getAttendeesCount(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getStatus(),
                booking.getCreatedAt()
        );
    }
}
