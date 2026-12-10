package com.fem.empleados.controller;

import com.fem.empleados.dto.EmpleadoDTOs.CargoRequest;
import com.fem.empleados.model.Cargo;
import com.fem.empleados.service.CargoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cargos")
public class CargoController {

    private final CargoService cargoService;

    public CargoController(CargoService cargoService) {
        this.cargoService = cargoService;
    }

    @GetMapping
    public List<Cargo> listar() {
        return cargoService.listarTodos();
    }

    @GetMapping("/{id}")
    public Cargo obtener(@PathVariable Integer id) {
        return cargoService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<Cargo> crear(@Valid @RequestBody CargoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cargoService.crear(request));
    }
}
