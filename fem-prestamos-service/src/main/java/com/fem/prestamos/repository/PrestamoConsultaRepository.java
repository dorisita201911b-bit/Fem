package com.fem.prestamos.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class PrestamoConsultaRepository {

    private final JdbcTemplate jdbcTemplate;

    public PrestamoConsultaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> reportePorTipoYEstado() {
        return jdbcTemplate.queryForList("""
                SELECT tp.nombre AS tipo_prestamo,
                       p.estado,
                       COUNT(*) AS cantidad,
                       COALESCE(SUM(p.monto), 0) AS total_monto,
                       COALESCE(SUM(p.cuota_mensual), 0) AS total_cuotas
                FROM prestamo p
                INNER JOIN tipo_prestamo tp ON tp.id_tipo = p.id_tipo
                GROUP BY tp.nombre, p.estado
                ORDER BY tp.nombre, p.estado
                """);
    }

    public List<Map<String, Object>> consultarEndeudamientoEmpleados() {
        return jdbcTemplate.queryForList("""
                SELECT e.id_empleado,
                       e.documento,
                       CONCAT(e.nombres, ' ', e.apellidos) AS empleado,
                       e.salario,
                       COALESCE(a.aporte_mensual, 0.00) AS aporte_mensual,
                       COALESCE(SUM(CASE WHEN p.estado IN ('solicitado', 'aprobado', 'en_pago') THEN p.cuota_mensual ELSE 0 END), 0.00) AS total_cuotas,
                       ROUND((COALESCE(SUM(CASE WHEN p.estado IN ('solicitado', 'aprobado', 'en_pago') THEN p.cuota_mensual ELSE 0 END), 0.00) / e.salario) * 100, 2) AS porcentaje_cuotas,
                       ROUND(((COALESCE(a.aporte_mensual, 0.00) + COALESCE(SUM(CASE WHEN p.estado IN ('solicitado', 'aprobado', 'en_pago') THEN p.cuota_mensual ELSE 0 END), 0.00)) / e.salario) * 100, 2) AS porcentaje_total_endeudamiento
                FROM empleado e
                LEFT JOIN afiliacion a ON a.id_empleado = e.id_empleado AND a.activa = TRUE
                LEFT JOIN prestamo p ON p.id_empleado = e.id_empleado
                WHERE e.activo = TRUE
                GROUP BY e.id_empleado, e.documento, e.nombres, e.apellidos, e.salario, a.aporte_mensual
                ORDER BY porcentaje_total_endeudamiento DESC
                """);
    }

    public List<Map<String, Object>> consultarPrestamosFirmas() {
        return jdbcTemplate.queryForList("""
                SELECT p.id_prestamo,
                       CONCAT(e.nombres, ' ', e.apellidos) AS empleado,
                       tp.nombre AS tipo_prestamo,
                       p.monto,
                       p.cuota_mensual,
                       p.estado AS estado_prestamo,
                       MAX(CASE WHEN f.firmante = 'empleado' THEN f.estado END) AS firma_empleado,
                       MAX(CASE WHEN f.firmante = 'gerente' THEN f.estado END) AS firma_gerente,
                       CASE WHEN SUM(CASE WHEN f.estado = 'firmado' THEN 1 ELSE 0 END) = 2
                            THEN 'APROBADO (2 firmas)'
                            ELSE 'PENDIENTE DE FIRMA' END AS resumen_firmas
                FROM prestamo p
                INNER JOIN empleado e ON e.id_empleado = p.id_empleado
                INNER JOIN tipo_prestamo tp ON tp.id_tipo = p.id_tipo
                LEFT JOIN firma f ON f.doc_tipo = 'prestamo' AND f.referencia_id = p.id_prestamo
                GROUP BY p.id_prestamo, e.nombres, e.apellidos, tp.nombre, p.monto, p.cuota_mensual, p.estado
                ORDER BY p.id_prestamo DESC
                """);
    }

    public List<Map<String, Object>> consultarRecaudadoPorTipo() {
        return jdbcTemplate.queryForList("""
                SELECT tp.id_tipo,
                       tp.nombre AS tipo_prestamo,
                       COUNT(DISTINCT p.id_prestamo) AS prestamos_con_recaudo,
                       COALESCE(SUM(dn.valor), 0.00) AS total_recaudado
                FROM tipo_prestamo tp
                LEFT JOIN prestamo p ON p.id_tipo = tp.id_tipo
                LEFT JOIN descuento_nomina dn ON dn.id_prestamo = p.id_prestamo AND dn.concepto = 'CUOTA_PRESTAMO'
                GROUP BY tp.id_tipo, tp.nombre
                ORDER BY total_recaudado DESC
                """);
    }
}
