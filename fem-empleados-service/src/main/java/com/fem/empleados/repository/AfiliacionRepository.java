package com.fem.empleados.repository;

import com.fem.empleados.model.Afiliacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AfiliacionRepository extends JpaRepository<Afiliacion, Integer> {

    Optional<Afiliacion> findByEmpleadoIdEmpleado(Integer idEmpleado);

    List<Afiliacion> findByActivaTrueOrderByIdAfiliacionAsc();
}
