package com.fem.firmas.controller;

import com.fem.firmas.dto.FirmaDTOs.FirmaResponse;
import com.fem.firmas.dto.FirmaDTOs.ValidarOtpRequest;
import com.fem.firmas.dto.FirmaDTOs.WhatsAppMensajeDTO;
import com.fem.firmas.service.FirmaService;
import com.fem.firmas.service.WhatsAppService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/firmas")
public class FirmaController {

    private final FirmaService firmaService;
    private final WhatsAppService whatsAppService;

    public FirmaController(FirmaService firmaService, WhatsAppService whatsAppService) {
        this.firmaService = firmaService;
        this.whatsAppService = whatsAppService;
    }

    @GetMapping
    public List<FirmaResponse> listar(
            @RequestParam(required = false) String docTipo,
            @RequestParam(required = false) Integer referenciaId) {
        return firmaService.listarFirmas(docTipo, referenciaId);
    }

    @PostMapping("/validar")
    public Map<String, Object> validarOtp(@Valid @RequestBody ValidarOtpRequest request) {
        return firmaService.validarOtp(request);
    }

    @PostMapping("/prestamo/{idPrestamo}/enviar-empleado")
    public FirmaResponse enviarOtpEmpleado(@PathVariable Integer idPrestamo) {
        return firmaService.enviarOtpPrestamoEmpleado(idPrestamo);
    }

    @PostMapping("/prestamo/{idPrestamo}/enviar-gerente")
    public FirmaResponse enviarOtpGerente(@PathVariable Integer idPrestamo) {
        return firmaService.enviarOtpPrestamoGerente(idPrestamo);
    }

    @GetMapping("/prestamo/{idPrestamo}/documento")
    public Map<String, Object> documentoPrestamo(@PathVariable Integer idPrestamo) {
        return firmaService.obtenerDocumentoPrestamo(idPrestamo);
    }

    @GetMapping("/prestamo/{idPrestamo}/pdf")
    public ResponseEntity<byte[]> exportarPdf(@PathVariable Integer idPrestamo) {
        byte[] pdf = firmaService.exportarPdfPrestamo(idPrestamo);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=pagare_fem_prestamo_" + idPrestamo + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/whatsapp-log")
    public List<WhatsAppMensajeDTO> whatsappLog() {
        return whatsAppService.obtenerHistorialReciente();
    }
}
