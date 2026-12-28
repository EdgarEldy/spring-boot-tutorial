package com.edgareldy.springboottutorial.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.edgareldy.springboottutorial.dto.common.ApiResponse;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.LockedException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

/**
 * Unit tests verifying that {@link GlobalExceptionHandler} maps each
 * exception type to the HTTP status and {@link ApiResponse}-wrapped
 * {@link ProblemDetail} shape the README's error-handling contract
 * requires.
 * <p>
 * Created edgar.muhamyangabo on 7/4/26
 * Author : edgar.muhamyangabo
 * Date : 7/4/26
 * Project : spring-boot-tutorial
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void _01_ShouldReturn404_WhenResourceNotFound() {
        HttpServletRequest request = mockRequest("/api/categories/99");

        ResponseEntity<ApiResponse<ProblemDetail>> response =
                handler.handleResourceNotFound(new ResourceNotFoundException("Category not found"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().message()).isEqualTo("Category not found");
        assertThat(response.getBody().data().getInstance()).isEqualTo(URI.create("/api/categories/99"));
        assertThat(response.getBody().data().getStatus()).isEqualTo(404);
        assertThat(response.getBody().data().getDetail()).isEqualTo("Category not found");
    }

    @Test
    void _02_ShouldReturn422_WhenBusinessRuleViolated() {
        HttpServletRequest request = mockRequest("/api/categories/1");

        ResponseEntity<ApiResponse<ProblemDetail>> response = handler.handleBusinessRule(
                new BusinessRuleException("Category still has products"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody().data().getStatus()).isEqualTo(422);
    }

    @Test
    void _03_ShouldReturn400_WhenTokenIsInvalid() {
        HttpServletRequest request = mockRequest("/api/v1/auth/activate-account");

        ResponseEntity<ApiResponse<ProblemDetail>> response = handler.handleInvalidToken(
                new InvalidTokenException("Activation token has expired"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().data().getStatus()).isEqualTo(400);
        assertThat(response.getBody().data().getDetail()).isEqualTo("Activation token has expired");
        assertThat(response.getBody().data().getTitle()).isEqualTo(HttpStatus.BAD_REQUEST.getReasonPhrase());
    }

    @Test
    void _04_ShouldReturn403_WhenAccessDenied() {
        HttpServletRequest request = mockRequest("/api/v1/users/1");

        ResponseEntity<ApiResponse<ProblemDetail>> response =
                handler.handleAccessDenied(new AccessDeniedException("Access is denied"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().message()).isEqualTo("Access denied");
        assertThat(response.getBody().data().getStatus()).isEqualTo(403);
        assertThat(response.getBody().data().getInstance()).isEqualTo(URI.create("/api/v1/users/1"));
    }

    @Test
    void _05_ShouldReturn401_WhenCredentialsAreBad() {
        HttpServletRequest request = mockRequest("/api/v1/auth/login");

        ResponseEntity<ApiResponse<ProblemDetail>> response =
                handler.handleBadCredentials(new BadCredentialsException("Bad credentials"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().message()).isEqualTo("Invalid username or password");
        assertThat(response.getBody().data().getStatus()).isEqualTo(401);
    }

    @Test
    void _06_ShouldReturn423_WhenAccountIsLocked() {
        HttpServletRequest request = mockRequest("/api/v1/auth/login");

        ResponseEntity<ApiResponse<ProblemDetail>> response =
                handler.handleLocked(new LockedException("Account is locked"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(423);
        assertThat(response.getBody().message()).isEqualTo("Account is locked");
        assertThat(response.getBody().data().getStatus()).isEqualTo(423);
    }

    @Test
    void _07_ShouldReturn403_WhenAccountIsDisabled() {
        HttpServletRequest request = mockRequest("/api/v1/auth/login");

        ResponseEntity<ApiResponse<ProblemDetail>> response =
                handler.handleDisabled(new DisabledException("Account is not activated"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().message()).isEqualTo("Account is not activated");
        assertThat(response.getBody().data().getStatus()).isEqualTo(403);
    }

    @Test
    void _08_ShouldReturn401_WhenGenericAuthenticationExceptionThrown() {
        HttpServletRequest request = mockRequest("/api/v1/auth/login");

        ResponseEntity<ApiResponse<ProblemDetail>> response = handler.handleAuthentication(
                new InsufficientAuthenticationException("Full authentication is required"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().data().getStatus()).isEqualTo(401);
    }

    @Test
    void _09_ShouldReturn409_WhenOptimisticLockingConflict() {
        HttpServletRequest request = mockRequest("/api/v1/products/1");

        ResponseEntity<ApiResponse<ProblemDetail>> response = handler.handleOptimisticLocking(
                new ObjectOptimisticLockingFailureException(Object.class, 1L), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().data().getStatus()).isEqualTo(409);
    }

    @Test
    void _10_ShouldReturn400WithFieldErrors_WhenValidationFails() {
        HttpServletRequest request = mockRequest("/api/v1/products");
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "productRequest");
        bindingResult.addError(new FieldError("productRequest", "unitPrice", "must be greater than 0"));
        MethodArgumentNotValidException ex =
                new MethodArgumentNotValidException(mock(MethodParameter.class), bindingResult);

        ResponseEntity<ApiResponse<ProblemDetail>> response = handler.handleValidation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        @SuppressWarnings("unchecked")
        Map<String, String> fieldErrors =
                (Map<String, String>) response.getBody().data().getProperties().get("fieldErrors");
        assertThat(fieldErrors).hasSize(1).containsEntry("unitPrice", "must be greater than 0");
    }

    @Test
    void _11_ShouldReturn500_WhenUnexpectedExceptionThrown() {
        HttpServletRequest request = mockRequest("/api/v1/orders");
        when(request.getMethod()).thenReturn("GET");

        ResponseEntity<ApiResponse<ProblemDetail>> response =
                handler.handleGeneric(new RuntimeException("boom"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().data().getStatus()).isEqualTo(500);
    }

    @Test
    void _12_ShouldReturn401_WhenJwtTokenExpired() {
        HttpServletRequest request = mockRequest("/api/v1/auth/token-info");

        ResponseEntity<ApiResponse<ProblemDetail>> response =
                handler.handleExpiredJwt(mock(ExpiredJwtException.class), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().data().getStatus()).isEqualTo(401);
        assertThat(response.getBody().message()).isEqualTo("JWT token has expired");
    }

    private HttpServletRequest mockRequest(String uri) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn(uri);
        return request;
    }

    @Test
    void frameworkExceptionKeepsItsOwnStatus() {
        org.springframework.mock.web.MockHttpServletRequest request =
                new org.springframework.mock.web.MockHttpServletRequest("PATCH", "/api/v1/nothing");

        var response = new GlobalExceptionHandler().handleGeneric(
                new org.springframework.web.HttpRequestMethodNotSupportedException("PATCH"), request);

        org.assertj.core.api.Assertions.assertThat(response.getStatusCode().value()).isEqualTo(405);
    }
}
