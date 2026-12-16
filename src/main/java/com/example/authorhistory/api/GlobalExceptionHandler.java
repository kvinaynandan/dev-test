package com.example.authorhistory.api;

import com.example.authorhistory.client.common.UpstreamClientException;
import com.example.authorhistory.service.AuthorNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Maps exceptions to RFC 9457 {@link ProblemDetail} responses. Validation errors (400) are handled
 * by the inherited {@link ResponseEntityExceptionHandler} methods.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AuthorNotFoundException.class)
    ProblemDetail handleAuthorNotFound(AuthorNotFoundException ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Author not found");
        problem.setProperty("author", ex.getAuthor());
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }

    @ExceptionHandler(UpstreamClientException.class)
    ProblemDetail handleUpstreamFailure(UpstreamClientException ex, HttpServletRequest request) {
        log.warn("Upstream failure: {}", ex.getMessage(), ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "The article data source is unavailable. Please retry later.");
        problem.setTitle("Upstream service error");
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }
}
