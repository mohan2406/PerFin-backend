package com.perfin.perfin_api.exception_handler;

import com.perfin.perfin_api.exception.InvalidRequestException;
import com.perfin.perfin_api.exception.ResourceConflictException;
import com.perfin.perfin_api.exception.ResourceNotFoundException;
import com.perfin.perfin_api.exception.UnauthorizedException;
import com.perfin.perfin_api.exception_handler.dto.ApiErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

@DisplayName("GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("POST", "/api/v1/users/me/transactions");
    }

    @Test
    @DisplayName("should map ResourceConflictException to 409 Conflict")
    void should_return409_when_resourceConflictException() {
        ResponseEntity<ApiErrorResponse> response =
                handler.handleConflict(new ResourceConflictException("Duplicate category"), request);

        assertErrorResponse(response, HttpStatus.CONFLICT, "Duplicate category");
    }

    @Test
    @DisplayName("should map DataIntegrityViolationException to 409 Conflict")
    void should_return409_when_dataIntegrityViolationException() {
        ResponseEntity<ApiErrorResponse> response =
                handler.handleDataIntegrityViolation(new DataIntegrityViolationException("unique_email"), request);

        assertErrorResponse(response, HttpStatus.CONFLICT, "Resource conflict or constraint violation");
    }

    @Test
    @DisplayName("should map InvalidRequestException and MissingServletRequestParameterException to 400 Bad Request")
    void should_return400_when_invalidRequestOrMissingParam() {
        ResponseEntity<ApiErrorResponse> invalidReqRes =
                handler.handleBadRequest(new InvalidRequestException("Start date cannot be after end date"), request);
        ResponseEntity<ApiErrorResponse> missingParamRes =
                handler.handleBadRequest(new MissingServletRequestParameterException("page", "Integer"), request);

        assertErrorResponse(invalidReqRes, HttpStatus.BAD_REQUEST, "Start date cannot be after end date");
        assertThat(missingParamRes.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(missingParamRes.getBody()).isNotNull();
        assertThat(missingParamRes.getBody().error()).isEqualTo("Bad Request");
    }

    @Test
    @DisplayName("should map HttpMessageNotReadableException to 400 Bad Request")
    void should_return400_when_httpMessageNotReadable() {
        HttpMessageNotReadableException ex =
                new HttpMessageNotReadableException("JSON parse error", mock(HttpInputMessage.class));

        ResponseEntity<ApiErrorResponse> response = handler.handleHttpMessageNotReadable(ex, request);

        assertErrorResponse(response, HttpStatus.BAD_REQUEST, "Malformed or unreadable request body");
    }

    @Test
    @DisplayName("should map MethodArgumentTypeMismatchException to 400 Bad Request")
    void should_return400_when_methodArgumentTypeMismatch() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "not-a-uuid", UUID.class, "transactionId", null, new IllegalArgumentException("bad uuid")
        );

        ResponseEntity<ApiErrorResponse> response = handler.handleTypeMismatch(ex, request);

        assertErrorResponse(response, HttpStatus.BAD_REQUEST, "Invalid value for parameter 'transactionId'");
    }

    @Test
    @DisplayName("should map UnauthorizedException to 401 Unauthorized")
    void should_return401_when_unauthorizedException() {
        ResponseEntity<ApiErrorResponse> response =
                handler.handleUnauthorized(new UnauthorizedException("Unauthorized, Sign in again"), request);

        assertErrorResponse(response, HttpStatus.UNAUTHORIZED, "Unauthorized, Sign in again");
    }

    @Test
    @DisplayName("should map AccessDeniedException to 403 Forbidden")
    void should_return403_when_accessDeniedException() {
        ResponseEntity<ApiErrorResponse> response =
                handler.handleAccessDenied(new AccessDeniedException("Forbidden"), request);

        assertErrorResponse(response, HttpStatus.FORBIDDEN, "Access denied");
    }

    @Test
    @DisplayName("should map ResourceNotFoundException and NoResourceFoundException to 404 Not Found")
    void should_return404_when_resourceNotFoundOrNoResourceFound() {
        ResponseEntity<ApiErrorResponse> resourceNotFoundRes =
                handler.handleResourceNotFound(new ResourceNotFoundException("Transaction not found"), request);
        ResponseEntity<ApiErrorResponse> noResourceRes =
                handler.handleNoResourceFound(new NoResourceFoundException(HttpMethod.GET, "/unknown", "/unknown"), request);

        assertErrorResponse(resourceNotFoundRes, HttpStatus.NOT_FOUND, "Transaction not found");
        assertErrorResponse(noResourceRes, HttpStatus.NOT_FOUND, "Resource not found");
    }

    @Test
    @DisplayName("should map HttpRequestMethodNotSupportedException to 405 Method Not Allowed")
    void should_return405_when_methodNotSupported() {
        HttpRequestMethodNotSupportedException ex =
                new HttpRequestMethodNotSupportedException("DELETE", List.of("GET", "POST"));

        ResponseEntity<ApiErrorResponse> response = handler.handleMethodNotSupported(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(405);
        assertThat(response.getBody().error()).isEqualTo("Method Not Allowed");
    }

    @Test
    @DisplayName("should map HttpMediaTypeNotAcceptableException to 406 Not Acceptable")
    void should_return406_when_mediaTypeNotAcceptable() {
        HttpMediaTypeNotAcceptableException ex =
                new HttpMediaTypeNotAcceptableException(List.of(MediaType.APPLICATION_JSON));

        ResponseEntity<ApiErrorResponse> response = handler.handleMediaTypeNotAcceptable(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_ACCEPTABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(406);
        assertThat(response.getBody().error()).isEqualTo("Not Acceptable");
    }

    @Test
    @DisplayName("should map HttpMediaTypeNotSupportedException to 415 Unsupported Media Type")
    void should_return415_when_mediaTypeNotSupported() {
        HttpMediaTypeNotSupportedException ex =
                new HttpMediaTypeNotSupportedException(MediaType.TEXT_PLAIN, List.of(MediaType.APPLICATION_JSON));

        ResponseEntity<ApiErrorResponse> response = handler.handleMediaTypeNotSupported(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(415);
        assertThat(response.getBody().error()).isEqualTo("Unsupported Media Type");
    }

    @Test
    @DisplayName("should map unhandled Exception to 500 Internal Server Error without leaking details")
    void should_return500_when_unhandledException() {
        ResponseEntity<ApiErrorResponse> response =
                handler.handleUnhandledException(new RuntimeException("sensitive internal stack info"), request);

        assertErrorResponse(response, HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
    }

    private void assertErrorResponse(
            ResponseEntity<ApiErrorResponse> response,
            HttpStatus expectedStatus,
            String expectedMessage
    ) {
        assertThat(response.getStatusCode()).isEqualTo(expectedStatus);
        ApiErrorResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(expectedStatus.value());
        assertThat(body.error()).isEqualTo(expectedStatus.getReasonPhrase());
        assertThat(body.message()).isEqualTo(expectedMessage);
        assertThat(body.path()).isEqualTo("/api/v1/users/me/transactions");
        assertThat(body.timestamp()).isNotNull();
    }
}
