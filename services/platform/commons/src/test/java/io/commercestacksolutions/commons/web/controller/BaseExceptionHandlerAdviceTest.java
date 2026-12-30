package io.commercestacksolutions.commons.web.controller;

import io.commercestacksolutions.commons.exception.DataIntegrityException;
import io.commercestacksolutions.commons.exception.EntityAlreadyExistsException;
import io.commercestacksolutions.commons.exception.InvalidParameterException;
import io.commercestacksolutions.commons.exception.NotFoundException;
import io.commercestacksolutions.commons.mapper.exception.DataMappingException;
import io.commercestacksolutions.commons.query.QueryFilterRuntimeException;
import io.commercestacksolutions.commons.query.exception.QueryParseException;
import io.commercestacksolutions.commons.service.entity.validation.exception.EntityValidationException;
import io.commercestacksolutions.commons.web.rest.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class BaseExceptionHandlerAdviceTest {

    private static class TestAdvice extends BaseExceptionHandlerAdvice {
    }

    private final TestAdvice advice = new TestAdvice();

    @Test
    void mapsNotFoundExceptionTo404WithErrorResponse() {
        ResponseEntity<ErrorResponse> response = advice.handleNotFoundException(new NotFoundException("missing"));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    void mapsValidationAndBadRequestExceptionsTo400() {
        assertEquals(HttpStatus.BAD_REQUEST,
                advice.handleEntityValidationException(new EntityValidationException("invalid", List.of())).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                advice.handleInvalidParameterException(new InvalidParameterException("bad")).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                advice.handleMissingServletRequestParameterException(
                        new MissingServletRequestParameterException("page", "int")).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                advice.handleQueryParseException(new QueryParseException("syntax")).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                advice.handleQueryFilterRuntimeException(
                        new QueryFilterRuntimeException(new InvalidParameterException("filter"))).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                advice.handleConversionException(new DataMappingException("mapping")).getStatusCode());
    }

    @Test
    void mapsAccessDeniedTo403WithEmptyBody() {
        ResponseEntity<ErrorResponse> response = advice.handleAccessDeniedException(new AccessDeniedException("denied"));
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void mapsConflictExceptionsTo409WithErrorResponse() {
        ResponseEntity<ErrorResponse> integrity = advice.handleDataIntegrityException(new DataIntegrityException("fk"));
        assertEquals(HttpStatus.CONFLICT, integrity.getStatusCode());
        assertNotNull(integrity.getBody());

        ResponseEntity<ErrorResponse> exists = advice.handleEntityAlreadyExistsException(new EntityAlreadyExistsException("dup"));
        assertEquals(HttpStatus.CONFLICT, exists.getStatusCode());
        assertNotNull(exists.getBody());
    }

    @Test
    void mapsNoResourceIOAndGenericExceptions() {
        NoResourceFoundException noRes = new NoResourceFoundException(HttpMethod.GET, "/unknown", null);
        assertEquals(HttpStatus.NOT_FOUND, advice.handleNoResourceFoundException(noRes).getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR,
                advice.handleIOException(new IOException("io")).getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR,
                advice.handleGenericException(new RuntimeException("boom")).getStatusCode());
    }

    @Test
    void mapsMethodNotSupportedTo405WithAllowHeader() {
        var ex = new org.springframework.web.HttpRequestMethodNotSupportedException("POST", List.of("GET"));
        ResponseEntity<Void> response = advice.handleMethodNotSupported(ex);
        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertEquals(java.util.Set.of(HttpMethod.GET), response.getHeaders().getAllow());
    }
}
