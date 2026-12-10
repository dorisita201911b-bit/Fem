package com.fem.firmas.controller;

import com.fem.firmas.dto.FirmaDTOs.SolicitarActualizacionRequest;
import com.fem.firmas.service.FirmaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/actualizaciones")
public class ActualizacionController {

    private final FirmaService firmaService;

    public ActualizacionController(FirmaService firmaService) {
        this.firmaService = firmaService;
    }

    @GetMapping
    public List<Map<String, Object>> listar() {
        return firmaService.listarActualizaciones();
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> solicitar(@Valid @RequestBody SolicitarActualizacionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(firmaService.solicitarActualizacionDatos(request));
    }
}
