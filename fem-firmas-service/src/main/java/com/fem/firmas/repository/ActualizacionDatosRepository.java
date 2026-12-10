package com.fem.firmas.repository;

import com.fem.firmas.model.ActualizacionDatos;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActualizacionDatosRepository extends JpaRepository<ActualizacionDatos, Integer> {
    List<ActualizacionDatos> findAllByOrderByIdActualizacionDesc();
}
