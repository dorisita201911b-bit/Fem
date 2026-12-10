package com.fem.empleados.repository;

import com.fem.empleados.model.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmpleadoRepository extends JpaRepository<Empleado, Integer> {

    boolean existsByDocumento(String documento);

    boolean existsByCelular(String celular);

    boolean existsByDocumentoAndIdEmpleadoNot(String documento, Integer idEmpleado);

    boolean existsByCelularAndIdEmpleadoNot(String celular, Integer idEmpleado);

    Optional<Empleado> findByDocumento(String documento);

    @Query("""
           SELECT e FROM Empleado e
           WHERE (:soloActivos = FALSE OR e.activo = TRUE)
             AND (:termino IS NULL OR :termino = ''
                  OR LOWER(e.documento) LIKE LOWER(CONCAT('%', :termino, '%'))
                  OR LOWER(e.apellidos) LIKE LOWER(CONCAT('%', :termino, '%'))
                  OR LOWER(e.nombres) LIKE LOWER(CONCAT('%', :termino, '%')))
           ORDER BY e.idEmpleado ASC
           """)
    List<Empleado> buscar(@Param("termino") String termino, @Param("soloActivos") boolean soloActivos);
}
