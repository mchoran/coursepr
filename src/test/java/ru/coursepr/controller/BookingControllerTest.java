package ru.coursepr.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.coursepr.domain.BookingStatus;
import ru.coursepr.dto.BookingRequest;
import ru.coursepr.dto.BookingResponse;
import ru.coursepr.exception.ConflictException;
import ru.coursepr.exception.GlobalExceptionHandler;
import ru.coursepr.service.BookingService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
@Import(GlobalExceptionHandler.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private BookingService bookingService;

    @Test
    void searchReturnsBookings() throws Exception {
        when(bookingService.search(1L, BookingStatus.CONFIRMED, null, null)).thenReturn(List.of(booking()));

        mockMvc.perform(get("/api/v1/bookings")
                        .param("roomId", "1")
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Планёрка"));
    }

    @Test
    void getReturnsBooking() throws Exception {
        when(bookingService.findById(5L)).thenReturn(booking());

        mockMvc.perform(get("/api/v1/bookings/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void createReturns201() throws Exception {
        when(bookingService.create(any())).thenReturn(booking());

        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void createOverlapReturns409() throws Exception {
        when(bookingService.create(any())).thenThrow(new ConflictException("Переговорная уже занята в выбранный интервал"));

        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request())))
                .andExpect(status().isConflict());
    }

    @Test
    void rescheduleReturnsUpdatedBooking() throws Exception {
        when(bookingService.reschedule(eq(5L), any())).thenReturn(booking());

        mockMvc.perform(put("/api/v1/bookings/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request())))
                .andExpect(status().isOk());
    }

    @Test
    void cancelReturnsCancelledBooking() throws Exception {
        BookingResponse cancelled = new BookingResponse(
                5L, 1L, "Альфа", "Планёрка", "Иван", "ivan@example.com", 4,
                LocalDateTime.of(2027, 1, 15, 10, 0),
                LocalDateTime.of(2027, 1, 15, 11, 0),
                BookingStatus.CANCELLED,
                LocalDateTime.of(2026, 12, 24, 9, 0)
        );
        when(bookingService.cancel(5L)).thenReturn(cancelled);

        mockMvc.perform(post("/api/v1/bookings/5/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    private static BookingRequest request() {
        return new BookingRequest(
                1L, "Планёрка", "Иван", "ivan@example.com", 4,
                LocalDateTime.of(2027, 1, 15, 10, 0),
                LocalDateTime.of(2027, 1, 15, 11, 0)
        );
    }

    private static BookingResponse booking() {
        return new BookingResponse(
                5L, 1L, "Альфа", "Планёрка", "Иван", "ivan@example.com", 4,
                LocalDateTime.of(2027, 1, 15, 10, 0),
                LocalDateTime.of(2027, 1, 15, 11, 0),
                BookingStatus.CONFIRMED,
                LocalDateTime.of(2026, 12, 24, 9, 0)
        );
    }
}
