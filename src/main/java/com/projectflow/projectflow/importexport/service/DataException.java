package com.projectflow.projectflow.importexport.service;

public class DataException extends RuntimeException {
    private final int status;
    public DataException(int status, String message) { super(message); this.status = status; }
    public int status() { return status; }
}
