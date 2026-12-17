package com.projectflow.projectflow.importexport.controller;

import com.projectflow.projectflow.common.response.ApiResponse;
import com.projectflow.projectflow.importexport.service.DataException;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(0)
@RestControllerAdvice(basePackages = {"com.projectflow.projectflow.importexport", "com.projectflow.projectflow.dashboard"})
public class Member6ExceptionHandler {
    @ExceptionHandler(DataException.class)
    public ResponseEntity<ApiResponse<Object>> handle(DataException e) {
        return ResponseEntity.status(e.status()).body(ApiResponse.error(e.getMessage()));
    }
}
