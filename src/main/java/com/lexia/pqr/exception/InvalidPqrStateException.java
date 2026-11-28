package com.lexia.pqr.exception;

/** Thrown when a status change breaks the PQR lifecycle rules. */
public class InvalidPqrStateException extends RuntimeException {
    public InvalidPqrStateException(String message) {
        super(message);
    }
}
