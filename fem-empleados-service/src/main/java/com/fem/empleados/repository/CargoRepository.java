package com.fem.empleados.repository;

import com.fem.empleados.model.Cargo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CargoRepository extends JpaRepository<Cargo, Integer> {
    boolean existsByNombreIgnoreCase(String nombre);
}
