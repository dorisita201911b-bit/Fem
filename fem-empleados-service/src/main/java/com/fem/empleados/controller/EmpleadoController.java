package com.fem.empleados.controller;

import com.fem.empleados.dto.EmpleadoDTOs.AfiliadoNominaResumenDTO;
import com.fem.empleados.dto.EmpleadoDTOs.AsignarCargoRequest;
import com.fem.empleados.dto.EmpleadoDTOs.EmpleadoAfiliacionEstadoDTO;
import com.fem.empleados.dto.EmpleadoDTOs.EmpleadoRequest;
import com.fem.empleados.dto.EmpleadoDTOs.EmpleadoResponse;
import com.fem.empleados.service.AfiliacionService;
import com.fem.empleados.service.EmpleadoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/empleados")
public class EmpleadoController {

    private final EmpleadoService empleadoService;
    private final AfiliacionService afiliacionService;

    public EmpleadoController(EmpleadoService empleadoService, AfiliacionService afiliacionService) {
        this.empleadoService = empleadoService;
        this.afiliacionService = afiliacionService;
    }

    @GetMapping
    public List<EmpleadoResponse> listar(
            @RequestParam(required = false) String termino,
            @RequestParam(defaultValue = "false") boolean soloActivos) {
        return empleadoService.listar(termino, soloActivos);
    }

    @GetMapping("/{id}")
    public EmpleadoResponse obtener(@PathVariable Integer id) {
        return empleadoService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<EmpleadoResponse> registrar(@Valid @RequestBody EmpleadoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(empleadoService.registrar(request));
    }

    @PutMapping("/{id}")
    public EmpleadoResponse actualizar(@PathVariable Integer id, @Valid @RequestBody EmpleadoRequest request) {
        return empleadoService.actualizar(id, request);
    }

    @PatchMapping("/{id}/cargo")
    public EmpleadoResponse asignarCargo(@PathVariable Integer id, @Valid @RequestBody AsignarCargoRequest request) {
        return empleadoService.asignarCargo(id, request);
    }

    @PatchMapping("/{id}/inactivar")
    public EmpleadoResponse inactivar(@PathVariable Integer id) {
        return empleadoService.cambiarEstadoActivo(id, false);
    }

    @PatchMapping("/{id}/activar")
    public EmpleadoResponse activar(@PathVariable Integer id) {
        return empleadoService.cambiarEstadoActivo(id, true);
    }

    @GetMapping("/{id}/afiliacion")
    public EmpleadoAfiliacionEstadoDTO estadoAfiliacion(@PathVariable Integer id) {
        return afiliacionService.consultarEstadoAfiliacionParaPrestamos(id);
    }

    @GetMapping("/afiliaciones/activas")
    public List<AfiliadoNominaResumenDTO> listarAfiliadosActivos() {
        return afiliacionService.listarAfiliadosActivosParaNomina();
    }
}
