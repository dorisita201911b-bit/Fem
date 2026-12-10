package com.fem.prestamos.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class PrestamoDTOs {

    public record TipoPrestamoRequest(
            @NotBlank(message = "El nombre del tipo de préstamo es obligatorio")
            @Size(max = 30, message = "El nombre no debe superar 30 caracteres")
            String nombre,

            @NotNull(message = "El monto máximo es obligatorio")
            @DecimalMin(value = "1.00", message = "El monto máximo debe ser mayor a cero")
            BigDecimal montoMax,

            @NotNull(message = "El plazo máximo es obligatorio")
            @Min(value = 1, message = "El plazo máximo debe ser al menos 1 mes")
            Integer plazoMax,

            @NotNull(message = "La tasa mensual es obligatoria")
            @DecimalMin(value = "0.00", message = "La tasa no puede ser negativa")
            BigDecimal tasa
    ) {}

    public record SolicitarPrestamoRequest(
            @NotNull(message = "El empleado es obligatorio")
            Integer idEmpleado,

            @NotNull(message = "El tipo de préstamo es obligatorio")
            Integer idTipo,

            @NotNull(message = "El monto solicitado es obligatorio")
            @DecimalMin(value = "1.00", message = "El monto debe ser mayor a cero")
            BigDecimal monto,

            @NotNull(message = "El plazo en meses es obligatorio")
            @Min(value = 1, message = "El plazo debe ser al menos 1 mes")
            Integer plazoMeses,

            Boolean descuentaNomina
    ) {}

    public record GenerarNominaRequest(
            @NotBlank(message = "El período es obligatorio (formato AAAA-MM)")
            @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "El período debe tener formato AAAA-MM, por ejemplo 2026-11")
            String periodo
    ) {}

    public record PrestamoResponse(
            Integer idPrestamo,
            Integer idEmpleado,
            String nombreEmpleado,
            String documentoEmpleado,
            Integer idTipo,
            String tipoNombre,
            BigDecimal monto,
            Integer plazoMeses,
            BigDecimal tasa,
            BigDecimal cuotaMensual,
            Boolean descuentaNomina,
            String estado,
            LocalDate fechaSolicitud
    ) {}

    public record EmpleadoExternoDTO(
            Integer idEmpleado,
            String documento,
            String nombres,
            String apellidos,
            String celular,
            String correo,
            String direccion,
            LocalDate fechaNacimiento,
            Integer cargoId,
            String cargoNombre,
            BigDecimal salario,
            Boolean activo
    ) {}

    public record AfiliacionExternaDTO(
            Integer idAfiliacion,
            Integer idEmpleado,
            String documento,
            String nombreCompleto,
            LocalDate fechaAfiliacion,
            BigDecimal aporteMensual,
            BigDecimal saldoAhorro,
            Boolean activa
    ) {}
}
