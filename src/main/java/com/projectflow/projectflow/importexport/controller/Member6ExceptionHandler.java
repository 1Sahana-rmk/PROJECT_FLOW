package com.projectflow.projectflow.importexport.controller;

import com.projectflow.projectflow.common.response.ApiResponse;
import com.projectflow.projectflow.importexport.service.DataException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Highest precedence so that a catch-all handler elsewhere cannot turn our 400/404/409/413 into a 500.
// It only matches DataException and only for the Member 6 controllers, so it cannot hide anyone else's errors.
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = {"com.projectflow.projectflow.importexport", "com.projectflow.projectflow.dashboard"})
public class Member6ExceptionHandler {
    @ExceptionHandler(DataException.class)
    public ResponseEntity<ApiResponse<Object>> handle(DataException e) {
        return ResponseEntity.status(e.status()).body(ApiResponse.error(e.getMessage()));
    }
}
