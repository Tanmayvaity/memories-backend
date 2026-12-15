package com.example.memories_backend.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.example.memories_backend.feature.auth.exception.DuplicateCredentialException;
import com.example.memories_backend.feature.memory.exception.InvalidTagIdException;
import com.example.memories_backend.feature.memory.exception.MemoryConflictException;
import com.example.memories_backend.feature.memory.exception.MemoryNotFoundException;
import com.example.memories_backend.feature.tag.exception.TagConflictException;
import com.example.memories_backend.feature.tag.exception.TagNotFoundException;

/** Maps controller exceptions to an ApiError. Filter-chain 401/403 are not seen here. */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/** Returns 400 with a message per invalid field. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiError> onValidationFailure(MethodArgumentNotValidException ex) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
		}
		return ResponseEntity.badRequest()
			.body(new ApiError(HttpStatus.BAD_REQUEST.value(), "Bad Request", "Validation failed",
					fieldErrors));
	}

	/** Returns 400. Covers a password over BCrypt's 72-byte limit. */
	@ExceptionHandler(IllegalArgumentException.class)
	ResponseEntity<ApiError> onIllegalArgument(IllegalArgumentException ex) {
		logger.warn("Rejected request: {}", ex.getMessage());
		return ResponseEntity.badRequest()
			.body(ApiError.of(HttpStatus.BAD_REQUEST.value(), "Bad Request", "Invalid request"));
	}

	/** Returns 409. */
	@ExceptionHandler(DuplicateCredentialException.class)
	ResponseEntity<ApiError> onDuplicate(DuplicateCredentialException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
			.body(ApiError.of(HttpStatus.CONFLICT.value(), "Conflict", ex.getMessage()));
	}

	/** Returns 400 for a path or query value of the wrong type, such as a malformed UUID. */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ResponseEntity<ApiError> onTypeMismatch(MethodArgumentTypeMismatchException ex) {
		return ResponseEntity.badRequest()
			.body(ApiError.of(HttpStatus.BAD_REQUEST.value(), "Bad Request",
					"Invalid value for " + ex.getName()));
	}

	/** Returns 400 for a missing required query parameter. */
	@ExceptionHandler(MissingServletRequestParameterException.class)
	ResponseEntity<ApiError> onMissingParameter(MissingServletRequestParameterException ex) {
		return ResponseEntity.badRequest()
			.body(ApiError.of(HttpStatus.BAD_REQUEST.value(), "Bad Request",
					"Missing parameter " + ex.getParameterName()));
	}

	/** Returns 409. */
	@ExceptionHandler(TagConflictException.class)
	ResponseEntity<ApiError> onTagConflict(TagConflictException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
			.body(ApiError.of(HttpStatus.CONFLICT.value(), "Conflict", ex.getMessage()));
	}

	/** Returns 409. */
	@ExceptionHandler(MemoryConflictException.class)
	ResponseEntity<ApiError> onMemoryConflict(MemoryConflictException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
			.body(ApiError.of(HttpStatus.CONFLICT.value(), "Conflict", ex.getMessage()));
	}

	/** Returns 400 naming the bad ids. */
	@ExceptionHandler(InvalidTagIdException.class)
	ResponseEntity<ApiError> onInvalidTagId(InvalidTagIdException ex) {
		return ResponseEntity.badRequest()
			.body(ApiError.of(HttpStatus.BAD_REQUEST.value(), "Bad Request", ex.getMessage()));
	}

	/** Returns 409 when a concurrent write beat this one. */
	@ExceptionHandler(ObjectOptimisticLockingFailureException.class)
	ResponseEntity<ApiError> onConcurrentWrite(ObjectOptimisticLockingFailureException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
			.body(ApiError.of(HttpStatus.CONFLICT.value(), "Conflict", "Changed by another request"));
	}

	/** Returns 404. */
	@ExceptionHandler(TagNotFoundException.class)
	ResponseEntity<ApiError> onTagNotFound(TagNotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
			.body(ApiError.of(HttpStatus.NOT_FOUND.value(), "Not Found", ex.getMessage()));
	}

	/** Returns 404. */
	@ExceptionHandler(MemoryNotFoundException.class)
	ResponseEntity<ApiError> onMemoryNotFound(MemoryNotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
			.body(ApiError.of(HttpStatus.NOT_FOUND.value(), "Not Found", ex.getMessage()));
	}

	/** Returns 400 for a malformed or missing JSON body. */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ApiError> onUnreadableBody(HttpMessageNotReadableException ex) {
		return ResponseEntity.badRequest()
			.body(ApiError.of(HttpStatus.BAD_REQUEST.value(), "Bad Request",
					"Malformed JSON request body"));
	}

	// 404, 405 and 415 must stay explicit, or the Exception catch-all turns them into 500.

	/** Returns 404. */
	@ExceptionHandler(NoResourceFoundException.class)
	ResponseEntity<ApiError> onNoResource(NoResourceFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
			.body(ApiError.of(HttpStatus.NOT_FOUND.value(), "Not Found", "No such endpoint"));
	}

	/** Returns 405. */
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ResponseEntity<ApiError> onMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
		return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
			.body(ApiError.of(HttpStatus.METHOD_NOT_ALLOWED.value(), "Method Not Allowed",
					"HTTP method not supported for this endpoint"));
	}

	/** Returns 415. */
	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	ResponseEntity<ApiError> onMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
		return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
			.body(ApiError.of(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(), "Unsupported Media Type",
					"Content-Type must be application/json"));
	}

	/** Returns 503, logging the cause and never returning it. */
	@ExceptionHandler({CannotCreateTransactionException.class, DataAccessResourceFailureException.class})
	ResponseEntity<ApiError> onDatabaseUnavailable(Exception ex) {
		logger.error("Database unavailable", ex);
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(DatabaseUnavailable.ERROR);
	}

	/** Returns 500, logging the cause and never returning it. */
	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiError> onUnexpected(Exception ex) {
		logger.error("Unhandled exception", ex);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
			.body(ApiError.of(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Internal Server Error",
					"Unexpected error"));
	}
}
