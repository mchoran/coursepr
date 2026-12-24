package ru.coursepr.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import ru.coursepr.dto.BookingRequest;
import ru.coursepr.repository.BookingRepository;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BookingApiIT extends AbstractPostgresIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingRepository bookingRepository;

    private long roomId;

    @BeforeEach
    void setUp() throws Exception {
        bookingRepository.deleteAll();
        MvcResult rooms = mockMvc.perform(get("/api/v1/rooms").param("onlyActive", "true"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode first = objectMapper.readTree(rooms.getResponse().getContentAsString()).get(0);
        roomId = first.get("id").asLong();
    }

    @Test
    void createSearchRescheduleAndCancelBooking() throws Exception {
        BookingRequest create = booking(
                roomId,
                "Планёрка",
                LocalDateTime.of(2027, 3, 10, 10, 0),
                LocalDateTime.of(2027, 3, 10, 11, 0)
        );

        MvcResult created = mockMvc.perform(post("/api/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn();

        long bookingId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/bookings/" + bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Планёрка"));

        mockMvc.perform(get("/api/v1/bookings")
                        .param("roomId", String.valueOf(roomId))
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        BookingRequest moved = booking(
                roomId,
                "Планёрка 2",
                LocalDateTime.of(2027, 3, 10, 12, 0),
                LocalDateTime.of(2027, 3, 10, 13, 0)
        );
        mockMvc.perform(put("/api/v1/bookings/" + bookingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(moved)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Планёрка 2"));

        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void overlappingBookingReturnsConflict() throws Exception {
        BookingRequest first = booking(
                roomId,
                "Первая",
                LocalDateTime.of(2027, 3, 11, 10, 0),
                LocalDateTime.of(2027, 3, 11, 11, 0)
        );
        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        BookingRequest overlap = booking(
                roomId,
                "Вторая",
                LocalDateTime.of(2027, 3, 11, 10, 30),
                LocalDateTime.of(2027, 3, 11, 11, 30)
        );
        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overlap)))
                .andExpect(status().isConflict());
    }

    @Test
    void cancelledSlotCanBeBookedAgain() throws Exception {
        BookingRequest first = booking(
                roomId,
                "Первая",
                LocalDateTime.of(2027, 3, 12, 10, 0),
                LocalDateTime.of(2027, 3, 12, 11, 0)
        );
        MvcResult created = mockMvc.perform(post("/api/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated())
                .andReturn();
        long bookingId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/cancel"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());
    }

    @Test
    void invalidBookingReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tooManyAttendeesReturnsUnprocessable() throws Exception {
        BookingRequest request = new BookingRequest(
                roomId,
                "Большая встреча",
                "Иван",
                "ivan@example.com",
                100,
                LocalDateTime.of(2027, 3, 13, 10, 0),
                LocalDateTime.of(2027, 3, 13, 11, 0)
        );

        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());
    }

    private static BookingRequest booking(long roomId, String title, LocalDateTime start, LocalDateTime end) {
        return new BookingRequest(roomId, title, "Иван Петров", "ivan.petrov@example.com", 3, start, end);
    }
}
