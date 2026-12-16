package com.example.bbsapi.comment.web;

import java.time.Instant;
import java.time.InstantSource;
import java.util.Objects;
import java.util.stream.Collectors;

import am.ik.yavi.core.ConstraintViolation;
import am.ik.yavi.core.ConstraintViolationsException;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.example.bbsapi.comment.CommentNotFoundException;

/**
 * Translates exceptions raised by comment endpoints into the common error response
 * format.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private final InstantSource instantSource;

	public GlobalExceptionHandler(InstantSource instantSource) {
		this.instantSource = instantSource;
	}

	@ExceptionHandler(ConstraintViolationsException.class)
	ResponseEntity<ErrorResponse> handleViolations(ConstraintViolationsException ex, HttpServletRequest request) {
		String message = ex.violations().stream().map(ConstraintViolation::message).collect(Collectors.joining("; "));
		return toResponse(
				errorBuilder(HttpStatus.BAD_REQUEST, request).message(message.isEmpty() ? "Invalid request" : message)
					.build());
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
		return toResponse(errorBuilder(HttpStatus.BAD_REQUEST, request).message("Malformed request body").build());
	}

	@ExceptionHandler(CommentNotFoundException.class)
	ResponseEntity<ErrorResponse> handleNotFound(CommentNotFoundException ex, HttpServletRequest request) {
		return toResponse(errorBuilder(HttpStatus.NOT_FOUND, request)
			.message(Objects.requireNonNullElse(ex.getMessage(), "Comment not found"))
			.build());
	}

	@ExceptionHandler(NoResourceFoundException.class)
	ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
		return toResponse(errorBuilder(HttpStatus.NOT_FOUND, request).message("Resource not found").build());
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request) {
		return toResponse(errorBuilder(HttpStatus.METHOD_NOT_ALLOWED, request)
			.message(Objects.requireNonNullElse(ex.getMessage(), "Method not allowed"))
			.build());
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request) {
		return toResponse(errorBuilder(HttpStatus.UNSUPPORTED_MEDIA_TYPE, request)
			.message("Content-Type must be application/json")
			.build());
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
		logger.error("Unexpected error while processing {}", request.getRequestURI(), ex);
		return toResponse(
				errorBuilder(HttpStatus.INTERNAL_SERVER_ERROR, request).message("Internal server error").build());
	}

	private ErrorResponse.Builder errorBuilder(HttpStatus status, HttpServletRequest request) {
		return ErrorResponse.builder()
			.timestamp(this.instantSource.instant())
			.status(status.value())
			.error(status.getReasonPhrase())
			.path(request.getRequestURI());
	}

	private static ResponseEntity<ErrorResponse> toResponse(ErrorResponse body) {
		return ResponseEntity.status(body.status()).body(body);
	}

	/** Common error response body for all endpoints. */
	public record ErrorResponse(Instant timestamp, int status, String error, String message, String path) {

		public static Builder builder() {
			return new Builder();
		}

		/** Builder for {@link ErrorResponse}. */
		public static final class Builder {

			@Nullable private Instant timestamp;

			private int status;

			@Nullable private String error;

			@Nullable private String message;

			@Nullable private String path;

			private Builder() {
			}

			public Builder timestamp(Instant timestamp) {
				this.timestamp = timestamp;
				return this;
			}

			public Builder status(int status) {
				this.status = status;
				return this;
			}

			public Builder error(String error) {
				this.error = error;
				return this;
			}

			public Builder message(String message) {
				this.message = message;
				return this;
			}

			public Builder path(String path) {
				this.path = path;
				return this;
			}

			public ErrorResponse build() {
				return new ErrorResponse(Objects.requireNonNull(this.timestamp, "timestamp is required"), this.status,
						Objects.requireNonNull(this.error, "error is required"),
						Objects.requireNonNull(this.message, "message is required"),
						Objects.requireNonNull(this.path, "path is required"));
			}

		}

	}

}
