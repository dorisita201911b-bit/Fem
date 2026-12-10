package com.fem.empleados.controller;

import com.fem.empleados.dto.EmpleadoDTOs.AfiliacionRequest;
import com.fem.empleados.dto.EmpleadoDTOs.AfiliacionResponse;
import com.fem.empleados.dto.EmpleadoDTOs.AporteRequest;
import com.fem.empleados.service.AfiliacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/afiliaciones")
public class AfiliacionController {

    private final AfiliacionService afiliacionService;

    public AfiliacionController(AfiliacionService afiliacionService) {
        this.afiliacionService = afiliacionService;
    }

    @GetMapping
    public List<AfiliacionResponse> listar() {
        return afiliacionService.listarTodas();
    }

    @GetMapping("/empleado/{idEmpleado}")
    public AfiliacionResponse obtenerPorEmpleado(@PathVariable Integer idEmpleado) {
        return afiliacionService.obtenerPorEmpleado(idEmpleado);
    }

    @PostMapping
    public ResponseEntity<AfiliacionResponse> afiliar(@Valid @RequestBody AfiliacionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(afiliacionService.afiliar(request));
    }

    @PostMapping("/{idAfiliacion}/aportes")
    public AfiliacionResponse registrarAporte(
            @PathVariable Integer idAfiliacion,
            @Valid @RequestBody AporteRequest request) {
        return afiliacionService.registrarAporte(idAfiliacion, request);
    }

    @GetMapping("/empleado/{idEmpleado}/estado-cuenta")
    public Map<String, Object> estadoCuenta(@PathVariable Integer idEmpleado) {
        return afiliacionService.consultarEstadoCuenta(idEmpleado);
    }
}
