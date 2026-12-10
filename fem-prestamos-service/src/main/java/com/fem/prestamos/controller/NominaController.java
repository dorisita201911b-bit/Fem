package com.fem.prestamos.controller;

import com.fem.prestamos.dto.PrestamoDTOs.GenerarNominaRequest;
import com.fem.prestamos.service.NominaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/nomina")
public class NominaController {

    private final NominaService nominaService;

    public NominaController(NominaService nominaService) {
        this.nominaService = nominaService;
    }

    @PostMapping("/generar")
    public Map<String, Object> generar(@Valid @RequestBody GenerarNominaRequest request) {
        return nominaService.generarDescuentosPeriodo(request.periodo());
    }

    @GetMapping("/reporte")
    public Map<String, Object> reporte(@RequestParam(defaultValue = "2026-11") String periodo) {
        return nominaService.obtenerReportePeriodo(periodo);
    }
}
