package com.fem.prestamos.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Repository
public class NominaConsultaRepository {

    private final JdbcTemplate jdbcTemplate;

    public NominaConsultaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> consultarDetalle(String periodo) {
        return jdbcTemplate.queryForList("""
                SELECT dn.id_descuento,
                       dn.periodo,
                       e.id_empleado,
                       e.documento,
                       CONCAT(e.nombres, ' ', e.apellidos) AS empleado,
                       dn.id_prestamo,
                       dn.concepto,
                       dn.valor,
                       dn.generado_el
                FROM descuento_nomina dn
                INNER JOIN empleado e ON e.id_empleado = dn.id_empleado
                WHERE dn.periodo = ?
                ORDER BY e.apellidos ASC, dn.concepto ASC
                """, periodo);
    }

    public List<Map<String, Object>> consultarTotalesPorEmpleado(String periodo) {
        return jdbcTemplate.queryForList("""
                SELECT e.id_empleado,
                       e.documento,
                       CONCAT(e.nombres, ' ', e.apellidos) AS empleado,
                       SUM(CASE WHEN dn.concepto = 'APORTE_FONDO' THEN dn.valor ELSE 0 END) AS total_aporte,
                       SUM(CASE WHEN dn.concepto = 'CUOTA_PRESTAMO' THEN dn.valor ELSE 0 END) AS total_cuotas,
                       SUM(dn.valor) AS total_descuento
                FROM descuento_nomina dn
                INNER JOIN empleado e ON e.id_empleado = dn.id_empleado
                WHERE dn.periodo = ?
                GROUP BY e.id_empleado, e.documento, e.nombres, e.apellidos
                ORDER BY total_descuento DESC
                """, periodo);
    }

    public BigDecimal consultarTotalRecaudado(String periodo) {
        return jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(valor), 0) FROM descuento_nomina WHERE periodo = ?",
                BigDecimal.class,
                periodo
        );
    }

    public boolean tieneDobleFirmaAprobada(Integer idPrestamo) {
        Integer firmas = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(DISTINCT firmante)
                FROM firma
                WHERE doc_tipo = 'prestamo'
                  AND referencia_id = ?
                  AND estado = 'firmado'
                  AND firmante IN ('empleado', 'gerente')
                """,
                Integer.class,
                idPrestamo
        );
        return firmas != null && firmas == 2;
    }
}
