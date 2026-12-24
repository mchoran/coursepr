package ru.coursepr.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import ru.coursepr.dto.ErrorResponse;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/v1/rooms");
    }

    @Test
    void notFoundMapsTo404() {
        ResponseEntity<ErrorResponse> response = handler.handleNotFound(new NotFoundException("нет"), request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("нет", response.getBody().message());
        assertEquals("/api/v1/rooms", response.getBody().path());
    }

    @Test
    void conflictMapsTo409() {
        ResponseEntity<ErrorResponse> response = handler.handleConflict(new ConflictException("занято"), request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("занято", response.getBody().message());
    }

    @Test
    void businessMapsTo422() {
        ResponseEntity<ErrorResponse> response = handler.handleBusiness(new BusinessException("правило"), request);

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertEquals("правило", response.getBody().message());
    }

    @Test
    void validationCollectsFieldErrors() throws Exception {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "roomRequest");
        bindingResult.addError(new FieldError("roomRequest", "name", "must not be blank"));
        MethodParameter parameter = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("sample", String.class), 0
        );
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Ошибка валидации запроса", response.getBody().message());
        assertTrue(response.getBody().details().getFirst().contains("name"));
    }

    @Test
    void constraintViolationMapsTo400() {
        @SuppressWarnings("unchecked")
        ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("available.minCapacity");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("must be greater than or equal to 1");
        ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));

        ResponseEntity<ErrorResponse> response = handler.handleConstraint(ex, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Ошибка валидации параметров", response.getBody().message());
        assertTrue(response.getBody().details().getFirst().contains("minCapacity"));
    }

    @Test
    void unreadableBodyMapsTo400() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("bad json", mock(org.springframework.http.HttpInputMessage.class));

        ResponseEntity<ErrorResponse> response = handler.handleBadRequest(ex, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Некорректный запрос", response.getBody().message());
    }

    @Test
    void typeMismatchMapsTo400() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "abc", Long.class, "id", null, new IllegalArgumentException("bad")
        );

        ResponseEntity<ErrorResponse> response = handler.handleBadRequest(ex, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @SuppressWarnings("unused")
    private void sample(String value) {
        // used only to build MethodParameter for validation tests
    }
}
