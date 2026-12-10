package com.example.webhook.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

//This class is for building our error handling and responses 

@RestControllerAdvice //Handles exceptions globally across your REST controllers
public class GlobalExceptionHandler {

    //Creating an error handling for PaymentWebhook argument in the receivePayment.. method
    @ExceptionHandler(MethodArgumentNotValidException.class)
    //Using Map<String, Object> "object" allows different data value types.
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
        MethodArgumentNotValidException exception
    ){
        //A LinkedHashMap preserves their insertion order:
        //Creating the errors map
        Map<String, String> errors = new LinkedHashMap<>();

        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }

        
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "Webhook validation failed");
        response.put("errors", errors);

        return ResponseEntity.badRequest().body(response);
    }
}
