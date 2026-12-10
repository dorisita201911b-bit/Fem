package com.fem.prestamos.service;

import com.fem.prestamos.dto.PrestamoDTOs.AfiliacionExternaDTO;
import com.fem.prestamos.model.DescuentoNomina;
import com.fem.prestamos.model.PlanPago;
import com.fem.prestamos.model.Prestamo;
import com.fem.prestamos.repository.DescuentoNominaRepository;
import com.fem.prestamos.repository.NominaConsultaRepository;
import com.fem.prestamos.repository.PlanPagoRepository;
import com.fem.prestamos.repository.PrestamoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Generacion de descuentos por nomina y reportes (RF-21, RF-22, RN-09, RN-10).
 */
@Service
public class NominaService {

    private final DescuentoNominaRepository descuentoNominaRepository;
    private final PrestamoRepository prestamoRepository;
    private final PlanPagoRepository planPagoRepository;
    private final EmpleadosClient empleadosClient;
    private final NominaConsultaRepository nominaConsultaRepository;

    public NominaService(
            DescuentoNominaRepository descuentoNominaRepository,
            PrestamoRepository prestamoRepository,
            PlanPagoRepository planPagoRepository,
            EmpleadosClient empleadosClient,
            NominaConsultaRepository nominaConsultaRepository) {
        this.descuentoNominaRepository = descuentoNominaRepository;
        this.prestamoRepository = prestamoRepository;
        this.planPagoRepository = planPagoRepository;
        this.empleadosClient = empleadosClient;
        this.nominaConsultaRepository = nominaConsultaRepository;
    }

    /**
     * RF-21 & RN-09: Genera aportes del fondo y cuotas solo de prestamos aprobados con doble firma.
     */
    @Transactional
    public Map<String, Object> generarDescuentosPeriodo(String periodo) {
        int aportesGenerados = 0;
        int cuotasGeneradas = 0;
        int omitidosSinDobleFirma = 0;

        // 1. Aportes mensuales de afiliados activos
        List<AfiliacionExternaDTO> afiliaciones = empleadosClient.listarAfiliaciones();
        for (AfiliacionExternaDTO af : afiliaciones) {
            if (!Boolean.TRUE.equals(af.activa())) {
                continue;
            }
            boolean yaExisteAporte = descuentoNominaRepository
                    .existsByPeriodoAndIdEmpleadoAndConcepto(periodo, af.idEmpleado(), "APORTE_FONDO");
            if (!yaExisteAporte) {
                DescuentoNomina desc = new DescuentoNomina();
                desc.setIdEmpleado(af.idEmpleado());
                desc.setIdPrestamo(null);
                desc.setPeriodo(periodo);
                desc.setConcepto("APORTE_FONDO");
                desc.setValor(af.aporteMensual());
                desc.setGeneradoEl(LocalDateTime.now());
                descuentoNominaRepository.save(desc);
                aportesGenerados++;
            }
        }

        // 2. Cuotas de prestamos aprobados o en_pago con descuenta_nomina = true
        List<Prestamo> candidatos = prestamoRepository
                .findByEstadoInAndDescuentaNominaTrueOrderByIdPrestamoAsc(List.of("aprobado", "en_pago"));

        for (Prestamo prestamo : candidatos) {
            // RN-09: Validar estrictamente que tenga las DOS firmas (empleado y gerente)
            if (!nominaConsultaRepository.tieneDobleFirmaAprobada(prestamo.getIdPrestamo())) {
                omitidosSinDobleFirma++;
                continue;
            }

            boolean yaExisteCuota = descuentoNominaRepository
                    .existsByPeriodoAndIdPrestamoAndConcepto(periodo, prestamo.getIdPrestamo(), "CUOTA_PRESTAMO");
            if (yaExisteCuota) {
                continue;
            }

            Optional<PlanPago> siguienteCuotaOpt = planPagoRepository
                    .findFirstByIdPrestamoAndPagadaFalseOrderByNumeroCuotaAsc(prestamo.getIdPrestamo());

            BigDecimal valorCuota = siguienteCuotaOpt
                    .map(PlanPago::getValorCuota)
                    .orElse(prestamo.getCuotaMensual());

            DescuentoNomina desc = new DescuentoNomina();
            desc.setIdEmpleado(prestamo.getIdEmpleado());
            desc.setIdPrestamo(prestamo.getIdPrestamo());
            desc.setPeriodo(periodo);
            desc.setConcepto("CUOTA_PRESTAMO");
            desc.setValor(valorCuota);
            desc.setGeneradoEl(LocalDateTime.now());
            descuentoNominaRepository.save(desc);
            cuotasGeneradas++;

            if (siguienteCuotaOpt.isPresent()) {
                PlanPago cuota = siguienteCuotaOpt.get();
                cuota.setPagada(Boolean.TRUE);
                planPagoRepository.save(cuota);
            }

            boolean quedanPendientes = planPagoRepository.existsByIdPrestamoAndPagadaFalse(prestamo.getIdPrestamo());
            prestamo.setEstado(quedanPendientes ? "en_pago" : "pagado");
            prestamoRepository.save(prestamo);
        }

        Map<String, Object> resumen = new LinkedHashMap<>();
        resumen.put("periodo", periodo);
        resumen.put("aportesGenerados", aportesGenerados);
        resumen.put("cuotasGeneradas", cuotasGeneradas);
        resumen.put("omitidosSinDobleFirma", omitidosSinDobleFirma);
        resumen.put("reporte", obtenerReportePeriodo(periodo));
        return resumen;
    }

    /**
     * RF-22: Reporte de descuentos por empleado y total recaudado en el periodo.
     */
    public Map<String, Object> obtenerReportePeriodo(String periodo) {
        List<Map<String, Object>> detalle = nominaConsultaRepository.consultarDetalle(periodo);
        List<Map<String, Object>> porEmpleado = nominaConsultaRepository.consultarTotalesPorEmpleado(periodo);
        BigDecimal totalRecaudado = nominaConsultaRepository.consultarTotalRecaudado(periodo);

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("periodo", periodo);
        respuesta.put("totalRecaudado", totalRecaudado != null ? totalRecaudado : BigDecimal.ZERO);
        respuesta.put("porEmpleado", porEmpleado);
        respuesta.put("detalle", detalle);
        return respuesta;
    }

}
