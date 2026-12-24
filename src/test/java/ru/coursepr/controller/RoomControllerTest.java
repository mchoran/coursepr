package ru.coursepr.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.coursepr.dto.RoomRequest;
import ru.coursepr.dto.RoomResponse;
import ru.coursepr.exception.GlobalExceptionHandler;
import ru.coursepr.exception.NotFoundException;
import ru.coursepr.service.RoomService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RoomController.class)
@Import(GlobalExceptionHandler.class)
class RoomControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RoomService roomService;

    @Test
    void listReturnsRooms() throws Exception {
        when(roomService.findAll(false)).thenReturn(List.of(room()));

        mockMvc.perform(get("/api/v1/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Альфа"));
    }

    @Test
    void getReturnsRoom() throws Exception {
        when(roomService.findById(1L)).thenReturn(room());

        mockMvc.perform(get("/api/v1/rooms/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getMissingRoomReturns404() throws Exception {
        when(roomService.findById(99L)).thenThrow(new NotFoundException("Переговорная не найдена: 99"));

        mockMvc.perform(get("/api/v1/rooms/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Переговорная не найдена: 99"));
    }

    @Test
    void createReturns201() throws Exception {
        RoomRequest request = new RoomRequest("Дельта", "2 этаж", 10, "desc", true, true, false, true);
        when(roomService.create(any())).thenReturn(room());

        mockMvc.perform(post("/api/v1/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Альфа"));
    }

    @Test
    void createInvalidBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateReturnsRoom() throws Exception {
        RoomRequest request = new RoomRequest("Альфа", "3 этаж", 8, "desc", true, true, false, true);
        when(roomService.update(eq(1L), any())).thenReturn(room());

        mockMvc.perform(put("/api/v1/rooms/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void deactivateReturns204() throws Exception {
        doNothing().when(roomService).deactivate(1L);

        mockMvc.perform(delete("/api/v1/rooms/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void availableReturnsRooms() throws Exception {
        LocalDateTime from = LocalDateTime.of(2027, 1, 15, 10, 0);
        LocalDateTime to = LocalDateTime.of(2027, 1, 15, 11, 0);
        when(roomService.findAvailable(from, to, 4)).thenReturn(List.of(room()));

        mockMvc.perform(get("/api/v1/rooms/available")
                        .param("from", "2027-01-15T10:00:00")
                        .param("to", "2027-01-15T11:00:00")
                        .param("minCapacity", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Альфа"));
    }

    private static RoomResponse room() {
        return new RoomResponse(1L, "Альфа", "3 этаж", 8, "desc", true, true, false, true);
    }
}
