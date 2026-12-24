package ru.coursepr.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import ru.coursepr.dto.RoomRequest;
import ru.coursepr.repository.BookingRepository;

import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RoomApiIT extends AbstractPostgresIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingRepository bookingRepository;

    @Test
    void liquibaseSeedsRooms() throws Exception {
        mockMvc.perform(get("/api/v1/rooms").param("onlyActive", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(3)));
    }

    @Test
    void createUpdateAndDeactivateRoom() throws Exception {
        bookingRepository.deleteAll();
        String name = "Room-" + UUID.randomUUID();
        RoomRequest create = new RoomRequest(name, "1 этаж", 6, "тест", true, false, true, true);

        MvcResult created = mockMvc.perform(post("/api/v1/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(name))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        RoomRequest update = new RoomRequest(name, "2 этаж", 9, "обновлено", false, true, true, true);
        mockMvc.perform(put("/api/v1/rooms/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacity").value(9))
                .andExpect(jsonPath("$.location").value("2 этаж"));

        mockMvc.perform(delete("/api/v1/rooms/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/rooms/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void duplicateRoomNameReturnsConflict() throws Exception {
        mockMvc.perform(post("/api/v1/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RoomRequest("Альфа", "x", 3, null, false, false, false, true)
                        )))
                .andExpect(status().isConflict());
    }

    @Test
    void missingRoomReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/rooms/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void availableRoomsRespectCapacity() throws Exception {
        bookingRepository.deleteAll();
        MvcResult result = mockMvc.perform(get("/api/v1/rooms/available")
                        .param("from", "2027-02-01T10:00:00")
                        .param("to", "2027-02-01T11:00:00")
                        .param("minCapacity", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode rooms = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode room : rooms) {
            if (room.get("capacity").asInt() < 10) {
                throw new AssertionError("Room capacity is below requested minimum");
            }
        }
    }
}
