package com.yogesh.bookmyshowbackend.controller;

import com.yogesh.bookmyshowbackend.dto.ApiError;
import com.yogesh.bookmyshowbackend.service.BookingConflictException;
import com.yogesh.bookmyshowbackend.service.ProfileConflictException;
import com.yogesh.bookmyshowbackend.service.ResourceNotFoundException;
import com.yogesh.bookmyshowbackend.service.SeatsUnAvailabelException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<ApiError> notFound(ResourceNotFoundException exception, HttpServletRequest request)
    {
        return error(HttpStatus.NOT_FOUND,exception.getMessage(),request);
    }

    @ExceptionHandler({BookingConflictException.class, ProfileConflictException.class, SeatsUnAvailabelException.class,
            PessimisticLockingFailureException.class, IllegalArgumentException.class})
    ResponseEntity<ApiError> conflict(RuntimeException exception,HttpServletRequest request)
    {
        return error(HttpStatus.CONFLICT,exception.getMessage(),request);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class,
            HandlerMethodValidationException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ApiError> validation(Exception exception,HttpServletRequest request)
    {
        return error(HttpStatus.BAD_REQUEST,"Request validation failed",request);
    }


    private ResponseEntity<ApiError> error(HttpStatus status,String msg,HttpServletRequest request)
    {
        return ResponseEntity.status(status).body(new ApiError(Instant.now(),status.value(),status.getReasonPhrase(),msg,request.getRequestURI()));
    }
}
