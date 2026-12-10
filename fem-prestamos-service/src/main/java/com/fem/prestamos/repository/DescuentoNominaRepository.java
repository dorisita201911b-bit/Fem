package com.fem.prestamos.repository;

import com.fem.prestamos.model.DescuentoNomina;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DescuentoNominaRepository extends JpaRepository<DescuentoNomina, Integer> {

    boolean existsByPeriodoAndIdEmpleadoAndConcepto(String periodo, Integer idEmpleado, String concepto);

    boolean existsByPeriodoAndIdPrestamoAndConcepto(String periodo, Integer idPrestamo, String concepto);

    List<DescuentoNomina> findByPeriodoOrderByIdEmpleadoAscConceptoAsc(String periodo);
}
