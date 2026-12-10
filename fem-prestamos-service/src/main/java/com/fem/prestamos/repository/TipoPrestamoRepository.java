package com.fem.prestamos.repository;

import com.fem.prestamos.model.TipoPrestamo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoPrestamoRepository extends JpaRepository<TipoPrestamo, Integer> {
    boolean existsByNombreIgnoreCase(String nombre);
}
