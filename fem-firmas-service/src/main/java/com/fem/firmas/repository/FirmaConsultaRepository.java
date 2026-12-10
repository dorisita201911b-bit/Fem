package com.fem.firmas.repository;

import com.fem.firmas.model.ActualizacionDatos;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class FirmaConsultaRepository {

    private final JdbcTemplate jdbcTemplate;

    public FirmaConsultaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Integer contarOtrosEmpleadosConCelular(String celular, Integer idEmpleado) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM empleado WHERE celular = ? AND id_empleado <> ?",
                Integer.class,
                celular,
                idEmpleado
        );
    }

    public Integer contarCargosPorId(Integer idCargo) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cargo WHERE id_cargo = ?",
                Integer.class,
                idCargo
        );
    }

    public List<Map<String, Object>> listarActualizaciones() {
        return jdbcTemplate.queryForList("""
                SELECT a.*,
                       CONCAT(e.nombres, ' ', e.apellidos) AS empleado_actual,
                       e.documento,
                       e.celular AS celular_actual,
                       c.nombre AS cargo_nuevo_nombre,
                       (SELECT f.id_firma FROM firma f
                        WHERE f.doc_tipo = 'actualizacion_datos' AND f.referencia_id = a.id_actualizacion
                        ORDER BY f.id_firma DESC LIMIT 1) AS ultima_firma_id,
                       (SELECT f.estado FROM firma f
                        WHERE f.doc_tipo = 'actualizacion_datos' AND f.referencia_id = a.id_actualizacion
                        ORDER BY f.id_firma DESC LIMIT 1) AS ultimo_estado_firma
                FROM actualizacion_datos a
                INNER JOIN empleado e ON e.id_empleado = a.id_empleado
                INNER JOIN cargo c ON c.id_cargo = a.cargo_id_nuevo
                ORDER BY a.id_actualizacion DESC
                """);
    }

    public List<Map<String, Object>> obtenerPlanPagos(Integer idPrestamo) {
        return jdbcTemplate.queryForList(
                "SELECT * FROM plan_pago WHERE id_prestamo = ? ORDER BY numero_cuota ASC",
                idPrestamo
        );
    }

    public int actualizarEmpleado(ActualizacionDatos actualizacion) {
        return jdbcTemplate.update(
                """
                UPDATE empleado
                SET nombres = ?, apellidos = ?, celular = ?, correo = ?, direccion = ?, cargo_id = ?, salario = ?
                WHERE id_empleado = ?
                """,
                actualizacion.getNombresNuevo(),
                actualizacion.getApellidosNuevo(),
                actualizacion.getCelularNuevo(),
                actualizacion.getCorreoNuevo(),
                actualizacion.getDireccionNuevo(),
                actualizacion.getCargoIdNuevo(),
                actualizacion.getSalarioNuevo(),
                actualizacion.getIdEmpleado()
        );
    }

    public int aprobarPrestamoSolicitado(Integer idPrestamo) {
        return jdbcTemplate.update(
                "UPDATE prestamo SET estado = 'aprobado' WHERE id_prestamo = ? AND estado = 'solicitado'",
                idPrestamo
        );
    }

    public List<Map<String, Object>> buscarEmpleado(Integer idEmpleado) {
        return jdbcTemplate.queryForList(
                "SELECT * FROM empleado WHERE id_empleado = ?",
                idEmpleado
        );
    }

    public List<Map<String, Object>> buscarPrestamoConEmpleado(Integer idPrestamo) {
        return jdbcTemplate.queryForList("""
                SELECT p.*,
                       tp.nombre AS tipo_nombre,
                       e.documento,
                       e.celular,
                       e.correo,
                       CONCAT(e.nombres, ' ', e.apellidos) AS nombre_empleado,
                       c.nombre AS cargo_nombre
                FROM prestamo p
                INNER JOIN tipo_prestamo tp ON tp.id_tipo = p.id_tipo
                INNER JOIN empleado e ON e.id_empleado = p.id_empleado
                INNER JOIN cargo c ON c.id_cargo = e.cargo_id
                WHERE p.id_prestamo = ?
                """, idPrestamo);
    }

    public List<Map<String, Object>> buscarGerenteActiva() {
        return jdbcTemplate.queryForList("""
                SELECT e.*
                FROM empleado e
                INNER JOIN cargo c ON c.id_cargo = e.cargo_id
                WHERE e.activo = TRUE
                  AND LOWER(c.nombre) LIKE '%gerente%'
                ORDER BY e.id_empleado ASC
                LIMIT 1
                """);
    }

    public List<Map<String, Object>> buscarContactoActualizacion(Integer idActualizacion) {
        return jdbcTemplate.queryForList("""
                SELECT e.celular, CONCAT(e.nombres, ' ', e.apellidos) AS nombre
                FROM actualizacion_datos a
                INNER JOIN empleado e ON e.id_empleado = a.id_empleado
                WHERE a.id_actualizacion = ?
                """, idActualizacion);
    }

    public List<Map<String, Object>> buscarContactoPrestamo(Integer idPrestamo) {
        return jdbcTemplate.queryForList("""
                SELECT e.celular, CONCAT(e.nombres, ' ', e.apellidos) AS nombre
                FROM prestamo p
                INNER JOIN empleado e ON e.id_empleado = p.id_empleado
                WHERE p.id_prestamo = ?
                """, idPrestamo);
    }
}
