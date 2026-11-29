package com.fairapp.config;

import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.fairapp.admin.BadRequestException;
import com.fairapp.listing.NotFoundException;

/**
 * Returns our own error messages (e.g. "Note is 31 words; the limit is 30 words") in the response body,
 * as standard problem-detail JSON. Only these exceptions are handled, because their messages are written
 * for API users; unexpected errors keep Spring's default response, which hides internal details.
 */
@RestControllerAdvice
public class ApiErrorHandler {

	@ExceptionHandler(BadRequestException.class)
	public ProblemDetail badRequest(BadRequestException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
	}

	@ExceptionHandler(NotFoundException.class)
	public ProblemDetail notFound(NotFoundException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
	}

	/** Lists every invalid field, e.g. "contacts[0].phone: must not be blank; title: must not be blank". */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail invalidFields(MethodArgumentNotValidException e) {
		String detail = e.getBindingResult().getFieldErrors().stream()
				.map(f -> f.getField() + ": " + f.getDefaultMessage())
				.sorted()
				.collect(Collectors.joining("; "));
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail.isEmpty() ? "Invalid request" : detail);
	}

	/** Broken JSON, or a value of the wrong kind (e.g. "locationType":"VENUE", a date like "20-12-2026"). */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ProblemDetail unreadable(HttpMessageNotReadableException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"Request body is not valid JSON or has a value of the wrong type (check enums, dates as 2026-12-20, times as 16:00)");
	}
}
