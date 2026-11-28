package com.lexia.pqr.exception;

/** Thrown when a requested PQR does not exist. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
