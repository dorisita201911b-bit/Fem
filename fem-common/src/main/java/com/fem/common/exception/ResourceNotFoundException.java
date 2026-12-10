package com.fem.common.exception;

/**
 * Excepcion lanzada cuando no se encuentra un recurso solicitado en el sistema.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
