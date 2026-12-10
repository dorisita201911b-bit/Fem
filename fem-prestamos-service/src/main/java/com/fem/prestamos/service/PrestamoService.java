package com.fem.prestamos.service;

import com.fem.common.exception.BusinessException;
import com.fem.common.exception.ResourceNotFoundException;
import com.fem.common.finance.AmortizacionUtil;
import com.fem.common.finance.AmortizacionUtil.CuotaPlanDTO;
import com.fem.prestamos.dto.PrestamoDTOs.*;
import com.fem.prestamos.model.PlanPago;
import com.fem.prestamos.model.Prestamo;
import com.fem.prestamos.model.TipoPrestamo;
import com.fem.prestamos.repository.PlanPagoRepository;
import com.fem.prestamos.repository.PrestamoConsultaRepository;
import com.fem.prestamos.repository.PrestamoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.*;

/**
 * Reglas de negocio de prestamos, amortizacion francesa y capacidad de endeudamiento
 * (RF-09..RF-12, RF-23, RN-02..RN-05, RN-10).
 */
@Service
public class PrestamoService {

    private static final BigDecimal LIMITE_ENDEUDAMIENTO = new BigDecimal("0.50");

    private final PrestamoRepository prestamoRepository;
    private final PlanPagoRepository planPagoRepository;
    private final TipoPrestamoService tipoPrestamoService;
    private final EmpleadosClient empleadosClient;
    private final PrestamoConsultaRepository prestamoConsultaRepository;

    public PrestamoService(
            PrestamoRepository prestamoRepository,
            PlanPagoRepository planPagoRepository,
            TipoPrestamoService tipoPrestamoService,
            EmpleadosClient empleadosClient,
            PrestamoConsultaRepository prestamoConsultaRepository) {
        this.prestamoRepository = prestamoRepository;
        this.planPagoRepository = planPagoRepository;
        this.tipoPrestamoService = tipoPrestamoService;
        this.empleadosClient = empleadosClient;
        this.prestamoConsultaRepository = prestamoConsultaRepository;
    }

    public List<PrestamoResponse> listar(String estado, Integer idTipo) {
        Map<Integer, EmpleadoExternoDTO> mapaEmpleados = cargarMapaEmpleados();
        return prestamoRepository.filtrar(estado, idTipo).stream()
                .map(p -> toResponse(p, mapaEmpleados.get(p.getIdEmpleado())))
                .toList();
    }

    public List<PrestamoResponse> listarPorEmpleado(Integer idEmpleado) {
        EmpleadoExternoDTO empleado = null;
        try {
            empleado = empleadosClient.obtenerEmpleado(idEmpleado);
        } catch (Exception ignored) {
        }
        final EmpleadoExternoDTO empFinal = empleado;
        return prestamoRepository.findByIdEmpleadoOrderByIdPrestamoDesc(idEmpleado).stream()
                .map(p -> toResponse(p, empFinal))
                .toList();
    }

    public PrestamoResponse obtenerPorId(Integer id) {
        Prestamo prestamo = buscarEntidad(id);
        EmpleadoExternoDTO emp = null;
        try {
            emp = empleadosClient.obtenerEmpleado(prestamo.getIdEmpleado());
        } catch (Exception ignored) {
        }
        return toResponse(prestamo, emp);
    }

    public Prestamo buscarEntidad(Integer id) {
        return prestamoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el préstamo con ID " + id));
    }

    public List<PlanPago> obtenerPlanPago(Integer idPrestamo) {
        buscarEntidad(idPrestamo);
        return planPagoRepository.findByIdPrestamoOrderByNumeroCuotaAsc(idPrestamo);
    }

    /**
     * Simulacion previa de cuota y tabla de amortizacion (RF-09, RF-11, RN-03, RN-04).
     */
    public Map<String, Object> simular(Integer idTipo, BigDecimal monto, Integer plazoMeses) {
        TipoPrestamo tipo = tipoPrestamoService.obtenerPorId(idTipo);
        validarParametrosTipo(tipo, monto, plazoMeses);

        BigDecimal cuota = AmortizacionUtil.calcularCuotaMensual(monto, tipo.getTasa(), plazoMeses);
        List<CuotaPlanDTO> plan = AmortizacionUtil.generarPlanPagos(monto, tipo.getTasa(), plazoMeses);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tipo", tipo.getNombre());
        result.put("tasaMensual", tipo.getTasa());
        result.put("monto", monto);
        result.put("plazoMeses", plazoMeses);
        result.put("cuotaMensual", cuota);
        result.put("planPagos", plan);
        return result;
    }

    /**
     * Solicita un prestamo aplicando RN-02, RN-03, RN-04, RN-05 y generando el plan de pagos (RF-11).
     */
    @Transactional
    public PrestamoResponse solicitar(SolicitarPrestamoRequest request) {
        // RN-02: Solo empleado activo y afiliado al fondo puede solicitar prestamo
        EmpleadoExternoDTO empleado = empleadosClient.obtenerEmpleado(request.idEmpleado());
        if (!Boolean.TRUE.equals(empleado.activo())) {
            throw new BusinessException("Solo un empleado activo puede solicitar un préstamo (RN-02).");
        }
        AfiliacionExternaDTO afiliacion = empleadosClient.obtenerAfiliacionPorEmpleado(request.idEmpleado());
        if (!Boolean.TRUE.equals(afiliacion.activa())) {
            throw new BusinessException("La afiliación del empleado al fondo no está activa (RN-02).");
        }

        // RN-04: Monto y plazo no superan parametros del tipo de prestamo
        TipoPrestamo tipo = tipoPrestamoService.obtenerPorId(request.idTipo());
        validarParametrosTipo(tipo, request.monto(), request.plazoMeses());

        // RN-03: Cuota fija con amortizacion francesa
        BigDecimal cuotaNueva = AmortizacionUtil.calcularCuotaMensual(request.monto(), tipo.getTasa(), request.plazoMeses());

        // RN-05 & RF-10: Capacidad de endeudamiento (aporte mensual + cuotas vigentes + nueva cuota <= 50% salario)
        BigDecimal cuotasActuales = prestamoRepository.sumarCuotasVigentesPorEmpleado(empleado.idEmpleado());
        BigDecimal aporteMensual = afiliacion.aporteMensual() != null ? afiliacion.aporteMensual() : BigDecimal.ZERO;
        BigDecimal totalCompromisos = aporteMensual.add(cuotasActuales).add(cuotaNueva);
        BigDecimal maximoPermitido = empleado.salario().multiply(LIMITE_ENDEUDAMIENTO).setScale(2, RoundingMode.HALF_UP);

        if (totalCompromisos.compareTo(maximoPermitido) > 0) {
            NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));
            throw new BusinessException(String.format(
                    "Capacidad de endeudamiento superada (RN-05): el total mensual (%s = aporte %s + cuotas actuales %s + nueva cuota %s) supera el 50%% del salario (%s).",
                    nf.format(totalCompromisos),
                    nf.format(aporteMensual),
                    nf.format(cuotasActuales),
                    nf.format(cuotaNueva),
                    nf.format(maximoPermitido)
            ));
        }

        Prestamo prestamo = new Prestamo();
        prestamo.setIdEmpleado(empleado.idEmpleado());
        prestamo.setTipoPrestamo(tipo);
        prestamo.setMonto(request.monto().setScale(2, RoundingMode.HALF_UP));
        prestamo.setPlazoMeses(request.plazoMeses());
        prestamo.setTasa(tipo.getTasa());
        prestamo.setCuotaMensual(cuotaNueva);
        prestamo.setDescuentaNomina(request.descuentaNomina() == null ? Boolean.TRUE : request.descuentaNomina());
        prestamo.setEstado("solicitado");
        prestamo.setFechaSolicitud(LocalDate.now());

        Prestamo guardado = prestamoRepository.save(prestamo);

        // RF-11: Generar y persistir tabla de amortizacion
        List<CuotaPlanDTO> cuotas = AmortizacionUtil.generarPlanPagos(guardado.getMonto(), guardado.getTasa(), guardado.getPlazoMeses());
        List<PlanPago> entidadesPlan = cuotas.stream().map(c -> {
            PlanPago pp = new PlanPago();
            pp.setIdPrestamo(guardado.getIdPrestamo());
            pp.setNumeroCuota(c.numeroCuota());
            pp.setValorCuota(c.valorCuota());
            pp.setAbonoCapital(c.abonoCapital());
            pp.setInteres(c.interes());
            pp.setSaldo(c.saldo());
            pp.setPagada(Boolean.FALSE);
            return pp;
        }).toList();
        planPagoRepository.saveAll(entidadesPlan);

        return toResponse(guardado, empleado);
    }

    /**
     * RF-12: Marcar o desmarcar descuento por nomina (libranza).
     */
    @Transactional
    public PrestamoResponse actualizarLibranza(Integer idPrestamo, boolean descuentaNomina) {
        Prestamo prestamo = buscarEntidad(idPrestamo);
        prestamo.setDescuentaNomina(descuentaNomina);
        Prestamo guardado = prestamoRepository.save(prestamo);
        EmpleadoExternoDTO emp = null;
        try {
            emp = empleadosClient.obtenerEmpleado(prestamo.getIdEmpleado());
        } catch (Exception ignored) {
        }
        return toResponse(guardado, emp);
    }

    /**
     * RF-23 (Deseable): Reporte de prestamos agrupados por tipo y estado.
     */
    public List<Map<String, Object>> reportePorTipoYEstado() {
        return prestamoConsultaRepository.reportePorTipoYEstado();
    }

    /**
     * Consultas de la seccion 6.2 del taller.
     */
    public List<Map<String, Object>> consultaEmpleadosEndeudamiento() {
        return prestamoConsultaRepository.consultarEndeudamientoEmpleados();
    }

    public List<Map<String, Object>> consultaPrestamosFirmas() {
        return prestamoConsultaRepository.consultarPrestamosFirmas();
    }

    public List<Map<String, Object>> consultaRecaudadoPorTipo() {
        return prestamoConsultaRepository.consultarRecaudadoPorTipo();
    }

    private void validarParametrosTipo(TipoPrestamo tipo, BigDecimal monto, Integer plazoMeses) {
        if (monto.compareTo(tipo.getMontoMax()) > 0) {
            throw new BusinessException("El monto solicitado (" + monto + ") supera el máximo permitido para "
                    + tipo.getNombre() + " (" + tipo.getMontoMax() + ") (RN-04).");
        }
        if (plazoMeses > tipo.getPlazoMax()) {
            throw new BusinessException("El plazo solicitado (" + plazoMeses + " meses) supera el máximo permitido para "
                    + tipo.getNombre() + " (" + tipo.getPlazoMax() + " meses) (RN-04).");
        }
    }

    private Map<Integer, EmpleadoExternoDTO> cargarMapaEmpleados() {
        Map<Integer, EmpleadoExternoDTO> map = new HashMap<>();
        try {
            List<AfiliacionExternaDTO> afiliaciones = empleadosClient.listarAfiliaciones();
            for (AfiliacionExternaDTO af : afiliaciones) {
                map.put(af.idEmpleado(), new EmpleadoExternoDTO(
                        af.idEmpleado(), af.documento(), af.nombreCompleto(), "",
                        null, null, null, null, null, null, null, Boolean.TRUE));
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    private PrestamoResponse toResponse(Prestamo p, EmpleadoExternoDTO emp) {
        String nombre = emp != null
                ? (emp.nombres() + (emp.apellidos() != null && !emp.apellidos().isBlank() ? " " + emp.apellidos() : ""))
                : "Empleado #" + p.getIdEmpleado();
        String doc = emp != null ? emp.documento() : "-";
        return new PrestamoResponse(
                p.getIdPrestamo(),
                p.getIdEmpleado(),
                nombre.trim(),
                doc,
                p.getTipoPrestamo().getIdTipo(),
                p.getTipoPrestamo().getNombre(),
                p.getMonto(),
                p.getPlazoMeses(),
                p.getTasa(),
                p.getCuotaMensual(),
                p.getDescuentaNomina(),
                p.getEstado(),
                p.getFechaSolicitud()
        );
    }
}
