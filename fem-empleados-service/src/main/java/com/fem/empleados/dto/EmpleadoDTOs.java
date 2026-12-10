package com.fem.empleados.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class EmpleadoDTOs {

    public record CargoRequest(
            @NotBlank(message = "El nombre del cargo es obligatorio")
            @Size(max = 80, message = "El nombre del cargo no debe superar 80 caracteres")
            String nombre,

            @NotNull(message = "El salario base del cargo es obligatorio")
            @DecimalMin(value = "0.01", message = "El salario debe ser mayor a cero")
            BigDecimal salario
    ) {}

    public record EmpleadoRequest(
            @NotBlank(message = "El documento es obligatorio")
            @Size(max = 15, message = "El documento no debe superar 15 caracteres")
            String documento,

            @NotBlank(message = "Los nombres son obligatorios")
            @Size(max = 60, message = "Los nombres no deben superar 60 caracteres")
            String nombres,

            @NotBlank(message = "Los apellidos son obligatorios")
            @Size(max = 60, message = "Los apellidos no deben superar 60 caracteres")
            String apellidos,

            @NotBlank(message = "El celular es obligatorio")
            @Size(max = 15, message = "El celular no debe superar 15 caracteres")
            String celular,

            @Email(message = "El correo electrónico no tiene un formato válido")
            @Size(max = 80, message = "El correo no debe superar 80 caracteres")
            String correo,

            @Size(max = 120, message = "La dirección no debe superar 120 caracteres")
            String direccion,

            @NotNull(message = "La fecha de nacimiento es obligatoria")
            @Past(message = "La fecha de nacimiento debe ser anterior a hoy")
            LocalDate fechaNacimiento,

            @NotNull(message = "El cargo es obligatorio")
            Integer cargoId,

            @DecimalMin(value = "0.01", message = "El salario debe ser mayor a cero")
            BigDecimal salario
    ) {}

    public record AsignarCargoRequest(
            @NotNull(message = "El cargo es obligatorio")
            Integer cargoId,

            @DecimalMin(value = "0.01", message = "El salario debe ser mayor a cero")
            BigDecimal salario
    ) {}

    public record AfiliacionRequest(
            @NotNull(message = "El empleado es obligatorio")
            Integer idEmpleado,

            @NotNull(message = "La fecha de afiliación es obligatoria")
            LocalDate fechaAfiliacion,

            @NotNull(message = "El aporte mensual es obligatorio")
            @DecimalMin(value = "1.00", message = "El aporte mensual debe ser mayor o igual a 1")
            BigDecimal aporteMensual
    ) {}

    public record AporteRequest(
            @NotNull(message = "El valor del aporte es obligatorio")
            @DecimalMin(value = "1.00", message = "El valor del aporte debe ser mayor a cero")
            BigDecimal valor
    ) {}

    public record EmpleadoResponse(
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

    public record AfiliacionResponse(
            Integer idAfiliacion,
            Integer idEmpleado,
            String documento,
            String nombreCompleto,
            LocalDate fechaAfiliacion,
            BigDecimal aporteMensual,
            BigDecimal saldoAhorro,
            Boolean activa
    ) {}

    public record EmpleadoAfiliacionEstadoDTO(
            Boolean existe,
            Boolean activo,
            Boolean afiliado,
            BigDecimal salario,
            BigDecimal aporteMensual
    ) {}

    public record AfiliadoNominaResumenDTO(
            Long empleadoId,
            BigDecimal aporteMensual
    ) {}
}
