package com.fairapp.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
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
}
