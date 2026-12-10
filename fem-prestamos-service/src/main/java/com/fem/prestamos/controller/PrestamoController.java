package com.fem.prestamos.controller;

import com.fem.prestamos.dto.PrestamoDTOs.PrestamoResponse;
import com.fem.prestamos.dto.PrestamoDTOs.SolicitarPrestamoRequest;
import com.fem.prestamos.model.PlanPago;
import com.fem.prestamos.service.PrestamoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/prestamos")
public class PrestamoController {

    private final PrestamoService prestamoService;

    public PrestamoController(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    @GetMapping
    public List<PrestamoResponse> listar(
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Integer idTipo) {
        return prestamoService.listar(estado, idTipo);
    }

    @GetMapping("/{id}")
    public PrestamoResponse obtener(@PathVariable Integer id) {
        return prestamoService.obtenerPorId(id);
    }

    @GetMapping("/empleado/{idEmpleado}")
    public List<PrestamoResponse> listarPorEmpleado(@PathVariable Integer idEmpleado) {
        return prestamoService.listarPorEmpleado(idEmpleado);
    }

    @GetMapping("/{id}/plan-pago")
    public List<PlanPago> planPago(@PathVariable Integer id) {
        return prestamoService.obtenerPlanPago(id);
    }

    @GetMapping("/simular")
    public Map<String, Object> simular(
            @RequestParam Integer idTipo,
            @RequestParam BigDecimal monto,
            @RequestParam Integer plazoMeses) {
        return prestamoService.simular(idTipo, monto, plazoMeses);
    }

    @PostMapping
    public ResponseEntity<PrestamoResponse> solicitar(@Valid @RequestBody SolicitarPrestamoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(prestamoService.solicitar(request));
    }

    @PatchMapping("/{id}/libranza")
    public PrestamoResponse actualizarLibranza(
            @PathVariable Integer id,
            @RequestParam boolean descuenta) {
        return prestamoService.actualizarLibranza(id, descuenta);
    }

    @GetMapping("/reportes/tipo-estado")
    public List<Map<String, Object>> reporteTipoYEstado() {
        return prestamoService.reportePorTipoYEstado();
    }

    @GetMapping("/reportes/endeudamiento-empleados")
    public List<Map<String, Object>> consultaEndeudamiento() {
        return prestamoService.consultaEmpleadosEndeudamiento();
    }

    @GetMapping("/reportes/prestamos-firmas")
    public List<Map<String, Object>> consultaPrestamosFirmas() {
        return prestamoService.consultaPrestamosFirmas();
    }

    @GetMapping("/reportes/recaudado-por-tipo")
    public List<Map<String, Object>> consultaRecaudadoPorTipo() {
        return prestamoService.consultaRecaudadoPorTipo();
    }
}
