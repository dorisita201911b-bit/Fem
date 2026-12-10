package com.fem.prestamos.controller;

import com.fem.prestamos.dto.PrestamoDTOs.TipoPrestamoRequest;
import com.fem.prestamos.model.TipoPrestamo;
import com.fem.prestamos.service.TipoPrestamoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tipos-prestamo")
public class TipoPrestamoController {

    private final TipoPrestamoService tipoPrestamoService;

    public TipoPrestamoController(TipoPrestamoService tipoPrestamoService) {
        this.tipoPrestamoService = tipoPrestamoService;
    }

    @GetMapping
    public List<TipoPrestamo> listar() {
        return tipoPrestamoService.listarTodos();
    }

    @GetMapping("/{id}")
    public TipoPrestamo obtener(@PathVariable Integer id) {
        return tipoPrestamoService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<TipoPrestamo> crear(@Valid @RequestBody TipoPrestamoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tipoPrestamoService.crear(request));
    }

    @PutMapping("/{id}")
    public TipoPrestamo actualizar(@PathVariable Integer id, @Valid @RequestBody TipoPrestamoRequest request) {
        return tipoPrestamoService.actualizar(id, request);
    }
}
