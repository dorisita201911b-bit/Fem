package com.fem.firmas.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "actualizacion_datos")
public class ActualizacionDatos {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_actualizacion")
    private Integer idActualizacion;

    @Column(name = "id_empleado", nullable = false)
    private Integer idEmpleado;

    @Column(name = "nombres_nuevo", nullable = false, length = 60)
    private String nombresNuevo;

    @Column(name = "apellidos_nuevo", nullable = false, length = 60)
    private String apellidosNuevo;

    @Column(name = "celular_nuevo", nullable = false, length = 15)
    private String celularNuevo;

    @Column(name = "correo_nuevo", length = 80)
    private String correoNuevo;

    @Column(name = "direccion_nuevo", length = 120)
    private String direccionNuevo;

    @Column(name = "cargo_id_nuevo", nullable = false)
    private Integer cargoIdNuevo;

    @Column(name = "salario_nuevo", nullable = false, precision = 12, scale = 2)
    private BigDecimal salarioNuevo;

    @Column(name = "estado", nullable = false, length = 15)
    private String estado = "pendiente";

    @Column(name = "fecha_solicitud", nullable = false)
    private LocalDateTime fechaSolicitud = LocalDateTime.now();

    public Integer getIdActualizacion() {
        return idActualizacion;
    }

    public void setIdActualizacion(Integer idActualizacion) {
        this.idActualizacion = idActualizacion;
    }

    public Integer getIdEmpleado() {
        return idEmpleado;
    }

    public void setIdEmpleado(Integer idEmpleado) {
        this.idEmpleado = idEmpleado;
    }

    public String getNombresNuevo() {
        return nombresNuevo;
    }

    public void setNombresNuevo(String nombresNuevo) {
        this.nombresNuevo = nombresNuevo;
    }

    public String getApellidosNuevo() {
        return apellidosNuevo;
    }

    public void setApellidosNuevo(String apellidosNuevo) {
        this.apellidosNuevo = apellidosNuevo;
    }

    public String getCelularNuevo() {
        return celularNuevo;
    }

    public void setCelularNuevo(String celularNuevo) {
        this.celularNuevo = celularNuevo;
    }

    public String getCorreoNuevo() {
        return correoNuevo;
    }

    public void setCorreoNuevo(String correoNuevo) {
        this.correoNuevo = correoNuevo;
    }

    public String getDireccionNuevo() {
        return direccionNuevo;
    }

    public void setDireccionNuevo(String direccionNuevo) {
        this.direccionNuevo = direccionNuevo;
    }

    public Integer getCargoIdNuevo() {
        return cargoIdNuevo;
    }

    public void setCargoIdNuevo(Integer cargoIdNuevo) {
        this.cargoIdNuevo = cargoIdNuevo;
    }

    public BigDecimal getSalarioNuevo() {
        return salarioNuevo;
    }

    public void setSalarioNuevo(BigDecimal salarioNuevo) {
        this.salarioNuevo = salarioNuevo;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(LocalDateTime fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }
}
