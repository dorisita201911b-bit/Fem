package com.fem.prestamos.repository;

import com.fem.prestamos.model.Prestamo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PrestamoRepository extends JpaRepository<Prestamo, Integer> {

    List<Prestamo> findByIdEmpleadoOrderByIdPrestamoDesc(Integer idEmpleado);

    List<Prestamo> findByEstadoInAndDescuentaNominaTrueOrderByIdPrestamoAsc(List<String> estados);

    @Query("""
           SELECT COALESCE(SUM(p.cuotaMensual), 0)
           FROM Prestamo p
           WHERE p.idEmpleado = :idEmpleado
             AND p.estado IN ('solicitado', 'aprobado', 'en_pago')
           """)
    BigDecimal sumarCuotasVigentesPorEmpleado(@Param("idEmpleado") Integer idEmpleado);

    @Query("""
           SELECT p FROM Prestamo p
           WHERE (:estado IS NULL OR :estado = '' OR p.estado = :estado)
             AND (:idTipo IS NULL OR p.tipoPrestamo.idTipo = :idTipo)
           ORDER BY p.idPrestamo DESC
           """)
    List<Prestamo> filtrar(@Param("estado") String estado, @Param("idTipo") Integer idTipo);
}
