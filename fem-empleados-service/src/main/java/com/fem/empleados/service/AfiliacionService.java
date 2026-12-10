package com.fem.empleados.service;

import com.fem.empleados.exception.BusinessException;
import com.fem.empleados.exception.ResourceNotFoundException;
import com.fem.empleados.dto.EmpleadoDTOs.AfiliacionRequest;
import com.fem.empleados.dto.EmpleadoDTOs.AfiliacionResponse;
import com.fem.empleados.dto.EmpleadoDTOs.AfiliadoNominaResumenDTO;
import com.fem.empleados.dto.EmpleadoDTOs.AporteRequest;
import com.fem.empleados.dto.EmpleadoDTOs.EmpleadoAfiliacionEstadoDTO;
import com.fem.empleados.repository.EmpleadoRepository;
import com.fem.empleados.model.Afiliacion;
import com.fem.empleados.model.Empleado;
import com.fem.empleados.repository.AfiliacionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reglas de negocio para afiliacion y aportes al fondo (RF-05, RF-06, RF-07).
 */
@Service
public class AfiliacionService {

    private final AfiliacionRepository afiliacionRepository;
    private final EmpleadoRepository empleadoRepository;
    private final EmpleadoService empleadoService;
    private final RestClient restClient;

    public AfiliacionService(
            AfiliacionRepository afiliacionRepository,
            EmpleadoRepository empleadoRepository,
            EmpleadoService empleadoService,
            @Value("${fem.services.prestamos-url}") String prestamosServiceUrl) {
        this.afiliacionRepository = afiliacionRepository;
        this.empleadoRepository = empleadoRepository;
        this.empleadoService = empleadoService;
        this.restClient = RestClient.builder().baseUrl(prestamosServiceUrl).build();
    }

    public List<AfiliacionResponse> listarTodas() {
        return afiliacionRepository.findAll().stream().map(this::toResponse).toList();
    }

    public AfiliacionResponse obtenerPorEmpleado(Integer idEmpleado) {
        Afiliacion afiliacion = afiliacionRepository.findByEmpleadoIdEmpleado(idEmpleado)
                .orElseThrow(() -> new ResourceNotFoundException("El empleado no tiene una afiliación registrada en el fondo."));
        return toResponse(afiliacion);
    }

    @Transactional
    public AfiliacionResponse afiliar(AfiliacionRequest request) {
        Empleado empleado = empleadoService.buscarEntidad(request.idEmpleado());
        if (!Boolean.TRUE.equals(empleado.getActivo())) {
            throw new BusinessException("No se puede afiliar a un empleado inactivo.");
        }
        if (request.aporteMensual().compareTo(empleado.getSalario().multiply(new BigDecimal("0.50"))) > 0) {
            throw new BusinessException("El aporte mensual no puede superar el 50% del salario del empleado.");
        }

        Afiliacion existente = afiliacionRepository.findByEmpleadoIdEmpleado(empleado.getIdEmpleado()).orElse(null);
        if (existente != null && Boolean.TRUE.equals(existente.getActiva())) {
            throw new BusinessException("El empleado ya cuenta con una afiliación activa al fondo.", HttpStatus.CONFLICT);
        }

        Afiliacion afiliacion = existente != null ? existente : new Afiliacion();
        afiliacion.setEmpleado(empleado);
        afiliacion.setFechaAfiliacion(request.fechaAfiliacion());
        afiliacion.setAporteMensual(request.aporteMensual());
        if (afiliacion.getSaldoAhorro() == null) {
            afiliacion.setSaldoAhorro(BigDecimal.ZERO);
        }
        afiliacion.setActiva(Boolean.TRUE);

        return toResponse(afiliacionRepository.save(afiliacion));
    }

    @Transactional
    public AfiliacionResponse registrarAporte(Integer idAfiliacion, AporteRequest request) {
        Afiliacion afiliacion = afiliacionRepository.findById(idAfiliacion)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la afiliación con ID " + idAfiliacion));

        if (!Boolean.TRUE.equals(afiliacion.getActiva()) || !Boolean.TRUE.equals(afiliacion.getEmpleado().getActivo())) {
            throw new BusinessException("Solo se pueden registrar aportes a afiliados activos.");
        }

        afiliacion.setSaldoAhorro(afiliacion.getSaldoAhorro().add(request.valor()));
        return toResponse(afiliacionRepository.save(afiliacion));
    }

    /**
     * RF-07 (Deseable): Estado de cuenta del afiliado integrando prestamos vigentes desde fem-prestamos-service.
     */
    public Map<String, Object> consultarEstadoCuenta(Integer idEmpleado) {
        Empleado empleado = empleadoService.buscarEntidad(idEmpleado);
        Afiliacion afiliacion = afiliacionRepository.findByEmpleadoIdEmpleado(idEmpleado)
                .orElseThrow(() -> new ResourceNotFoundException("El empleado no está afiliado al fondo."));

        List<Map<String, Object>> prestamos;
        String notaPrestamos = null;
        try {
            prestamos = restClient.get()
                    .uri("/api/prestamos/empleado/{id}", idEmpleado)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
        } catch (Exception ex) {
            prestamos = Collections.emptyList();
            notaPrestamos = "No fue posible consultar el servicio de préstamos en este momento.";
        }

        Map<String, Object> estadoCuenta = new LinkedHashMap<>();
        estadoCuenta.put("empleado", empleadoService.toResponse(empleado));
        estadoCuenta.put("afiliacion", toResponse(afiliacion));
        estadoCuenta.put("prestamos", prestamos);
        if (notaPrestamos != null) {
            estadoCuenta.put("aviso", notaPrestamos);
        }
        return estadoCuenta;
    }

    /**
     * Endpoint de integracion para Prestamo-Service (:8082):
     * GET /api/empleados/{empleadoId}/afiliacion
     */
    public EmpleadoAfiliacionEstadoDTO consultarEstadoAfiliacionParaPrestamos(Integer idEmpleado) {
        Empleado empleado = empleadoRepository.findById(idEmpleado).orElse(null);
        if (empleado == null) {
            return new EmpleadoAfiliacionEstadoDTO(false, false, false, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        Afiliacion af = afiliacionRepository.findByEmpleadoIdEmpleado(idEmpleado).orElse(null);
        boolean afiliado = af != null && Boolean.TRUE.equals(af.getActiva());
        BigDecimal aporte = afiliado ? af.getAporteMensual() : BigDecimal.ZERO;
        return new EmpleadoAfiliacionEstadoDTO(
                true,
                Boolean.TRUE.equals(empleado.getActivo()),
                afiliado,
                empleado.getSalario(),
                aporte
        );
    }

    /**
     * Endpoint de integracion para Nomina-Service (:8083):
     * GET /api/empleados/afiliaciones/activas
     */
    public List<AfiliadoNominaResumenDTO> listarAfiliadosActivosParaNomina() {
        return afiliacionRepository.findByActivaTrueOrderByIdAfiliacionAsc().stream()
                .filter(a -> Boolean.TRUE.equals(a.getEmpleado().getActivo()))
                .map(a -> new AfiliadoNominaResumenDTO(
                        a.getEmpleado().getIdEmpleado().longValue(),
                        a.getAporteMensual()))
                .toList();
    }

    private AfiliacionResponse toResponse(Afiliacion a) {
        Empleado e = a.getEmpleado();
        return new AfiliacionResponse(
                a.getIdAfiliacion(),
                e.getIdEmpleado(),
                e.getDocumento(),
                e.getNombres() + " " + e.getApellidos(),
                a.getFechaAfiliacion(),
                a.getAporteMensual(),
                a.getSaldoAhorro(),
                a.getActiva()
        );
    }
}
