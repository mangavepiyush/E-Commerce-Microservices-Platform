package com.piyushmangave.orderservice.advices;

import org.springframework.web.client.RestClientResponseException;
import org.springframework.http.ResponseEntity;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.piyushmangave.orderservice.dtos.errors.ErrorResponseDto;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;

@ControllerAdvice
@RestController
public class ExceptionAdvices {

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<ErrorResponseDto> downstreamError(RestClientResponseException ex) {
        ErrorResponseDto error = new ErrorResponseDto();
        error.setStatus("ERROR");
        boolean conflict = ex.getStatusCode().value() == 409;
        error.setMessage(conflict ? "Insufficient inventory" : "Upstream service request failed");
        return ResponseEntity.status(conflict ? HttpStatus.CONFLICT : HttpStatus.BAD_GATEWAY).body(error);
    }

    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponseDto handleRuntimeException(RuntimeException e) {
        ErrorResponseDto dto = new ErrorResponseDto();
        dto.setStatus("ERROR");
        dto.setMessage(e.getMessage());
        return dto;
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleException() {
        return "something went wrong";
    }
}
