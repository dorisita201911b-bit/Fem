package com.fem.prestamos.repository;

import com.fem.prestamos.model.PlanPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlanPagoRepository extends JpaRepository<PlanPago, Integer> {

    List<PlanPago> findByIdPrestamoOrderByNumeroCuotaAsc(Integer idPrestamo);

    Optional<PlanPago> findFirstByIdPrestamoAndPagadaFalseOrderByNumeroCuotaAsc(Integer idPrestamo);

    boolean existsByIdPrestamoAndPagadaFalse(Integer idPrestamo);
}
