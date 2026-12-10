package com.fem.firmas.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "firma")
public class Firma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_firma")
    private Integer idFirma;

    @Column(name = "doc_tipo", nullable = false, length = 25)
    private String docTipo;

    @Column(name = "referencia_id", nullable = false)
    private Integer referenciaId;

    @Column(name = "id_prestamo")
    private Integer idPrestamo;

    @Column(name = "id_actualizacion")
    private Integer idActualizacion;

    @Column(name = "firmante", nullable = false, length = 15)
    private String firmante;

    @Column(name = "codigo_otp", nullable = false, length = 6)
    private String codigoOtp;

    @Column(name = "intentos_fallidos", nullable = false)
    private Integer intentosFallidos = 0;

    @Column(name = "enviado_el", nullable = false)
    private LocalDateTime enviadoEl;

    @Column(name = "firmado_el")
    private LocalDateTime firmadoEl;

    @Column(name = "estado", nullable = false, length = 12)
    private String estado = "pendiente";

    public Integer getIdFirma() {
        return idFirma;
    }

    public void setIdFirma(Integer idFirma) {
        this.idFirma = idFirma;
    }

    public String getDocTipo() {
        return docTipo;
    }

    public void setDocTipo(String docTipo) {
        this.docTipo = docTipo;
    }

    public Integer getReferenciaId() {
        return referenciaId;
    }

    public void setReferenciaId(Integer referenciaId) {
        this.referenciaId = referenciaId;
    }

    public Integer getIdPrestamo() {
        return idPrestamo;
    }

    public void setIdPrestamo(Integer idPrestamo) {
        this.idPrestamo = idPrestamo;
    }

    public Integer getIdActualizacion() {
        return idActualizacion;
    }

    public void setIdActualizacion(Integer idActualizacion) {
        this.idActualizacion = idActualizacion;
    }

    public String getFirmante() {
        return firmante;
    }

    public void setFirmante(String firmante) {
        this.firmante = firmante;
    }

    public String getCodigoOtp() {
        return codigoOtp;
    }

    public void setCodigoOtp(String codigoOtp) {
        this.codigoOtp = codigoOtp;
    }

    public Integer getIntentosFallidos() {
        return intentosFallidos;
    }

    public void setIntentosFallidos(Integer intentosFallidos) {
        this.intentosFallidos = intentosFallidos;
    }

    public LocalDateTime getEnviadoEl() {
        return enviadoEl;
    }

    public void setEnviadoEl(LocalDateTime enviadoEl) {
        this.enviadoEl = enviadoEl;
    }

    public LocalDateTime getFirmadoEl() {
        return firmadoEl;
    }

    public void setFirmadoEl(LocalDateTime firmadoEl) {
        this.firmadoEl = firmadoEl;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
