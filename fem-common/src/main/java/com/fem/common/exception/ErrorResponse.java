package com.fem.common.exception;

import java.time.LocalDateTime;

/**
 * Estructura uniforme de respuestas de error en espanol.
 */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String mensaje,
        String ruta
) {
}
