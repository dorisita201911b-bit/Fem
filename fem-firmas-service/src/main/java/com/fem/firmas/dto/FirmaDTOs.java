package com.fem.firmas.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class FirmaDTOs {

    public record SolicitarActualizacionRequest(
            @NotNull(message = "El empleado es obligatorio")
            Integer idEmpleado,

            @NotBlank(message = "Los nombres son obligatorios")
            @Size(max = 60, message = "Los nombres no deben superar 60 caracteres")
            String nombresNuevo,

            @NotBlank(message = "Los apellidos son obligatorios")
            @Size(max = 60, message = "Los apellidos no deben superar 60 caracteres")
            String apellidosNuevo,

            @NotBlank(message = "El celular es obligatorio")
            @Size(max = 15, message = "El celular no debe superar 15 caracteres")
            String celularNuevo,

            @Email(message = "El correo electrónico no tiene un formato válido")
            @Size(max = 80, message = "El correo no debe superar 80 caracteres")
            String correoNuevo,

            @Size(max = 120, message = "La dirección no debe superar 120 caracteres")
            String direccionNuevo,

            @NotNull(message = "El cargo es obligatorio")
            Integer cargoIdNuevo,

            @NotNull(message = "El salario es obligatorio")
            @DecimalMin(value = "0.01", message = "El salario debe ser mayor a cero")
            BigDecimal salarioNuevo
    ) {}

    public record ValidarOtpRequest(
            @NotNull(message = "El identificador de la firma es obligatorio")
            Integer idFirma,

            @NotBlank(message = "El código OTP es obligatorio")
            @Pattern(regexp = "^\\d{6}$", message = "El código OTP debe tener exactamente 6 dígitos")
            String codigoOtp
    ) {}

    public record WhatsAppMensajeDTO(
            LocalDateTime fechaHora,
            String celularDestino,
            String destinatario,
            String docTipo,
            Integer referenciaId,
            String mensaje,
            String proveedor
    ) {}

    public record FirmaResponse(
            Integer idFirma,
            String docTipo,
            Integer referenciaId,
            String firmante,
            Integer intentosFallidos,
            LocalDateTime enviadoEl,
            LocalDateTime firmadoEl,
            String estado,
            String celularDestino,
            String nombreFirmante
    ) {}
}
