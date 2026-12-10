package com.fem.empleados.service;

import com.fem.empleados.exception.BusinessException;
import com.fem.empleados.exception.ResourceNotFoundException;
import com.fem.empleados.dto.EmpleadoDTOs.AsignarCargoRequest;
import com.fem.empleados.dto.EmpleadoDTOs.EmpleadoRequest;
import com.fem.empleados.dto.EmpleadoDTOs.EmpleadoResponse;
import com.fem.empleados.model.Cargo;
import com.fem.empleados.model.Empleado;
import com.fem.empleados.repository.EmpleadoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Reglas de negocio para empleados y cargos (RF-01..RF-04, RN-01).
 */
@Service
public class EmpleadoService {

    private final EmpleadoRepository empleadoRepository;
    private final CargoService cargoService;

    public EmpleadoService(EmpleadoRepository empleadoRepository, CargoService cargoService) {
        this.empleadoRepository = empleadoRepository;
        this.cargoService = cargoService;
    }

    public List<EmpleadoResponse> listar(String termino, boolean soloActivos) {
        return empleadoRepository.buscar(termino, soloActivos).stream()
                .map(this::toResponse)
                .toList();
    }

    public EmpleadoResponse obtenerPorId(Integer id) {
        return toResponse(buscarEntidad(id));
    }

    public Empleado buscarEntidad(Integer id) {
        return empleadoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el empleado con ID " + id));
    }

    @Transactional
    public EmpleadoResponse registrar(EmpleadoRequest request) {
        String documento = request.documento().trim();
        String celular = request.celular().trim();

        // RN-01: documento y celular son unicos
        if (empleadoRepository.existsByDocumento(documento)) {
            throw new BusinessException("Ya existe un empleado registrado con el documento " + documento + ".", HttpStatus.CONFLICT);
        }
        if (empleadoRepository.existsByCelular(celular)) {
            throw new BusinessException("Ya existe un empleado registrado con el celular " + celular + ".", HttpStatus.CONFLICT);
        }

        Cargo cargo = cargoService.obtenerPorId(request.cargoId());
        BigDecimal salarioAplicado = request.salario() != null ? request.salario() : cargo.getSalario();

        Empleado empleado = new Empleado();
        empleado.setDocumento(documento);
        empleado.setNombres(request.nombres().trim());
        empleado.setApellidos(request.apellidos().trim());
        empleado.setCelular(celular);
        empleado.setCorreo(request.correo() != null ? request.correo().trim() : null);
        empleado.setDireccion(request.direccion() != null ? request.direccion().trim() : null);
        empleado.setFechaNacimiento(request.fechaNacimiento());
        empleado.setCargo(cargo);
        empleado.setSalario(salarioAplicado);
        empleado.setActivo(Boolean.TRUE);

        return toResponse(empleadoRepository.save(empleado));
    }

    @Transactional
    public EmpleadoResponse actualizar(Integer id, EmpleadoRequest request) {
        Empleado empleado = buscarEntidad(id);
        String documento = request.documento().trim();
        String celular = request.celular().trim();

        // RN-01
        if (empleadoRepository.existsByDocumentoAndIdEmpleadoNot(documento, id)) {
            throw new BusinessException("El documento " + documento + " ya pertenece a otro empleado.", HttpStatus.CONFLICT);
        }
        if (empleadoRepository.existsByCelularAndIdEmpleadoNot(celular, id)) {
            throw new BusinessException("El celular " + celular + " ya pertenece a otro empleado.", HttpStatus.CONFLICT);
        }

        Cargo cargo = cargoService.obtenerPorId(request.cargoId());
        BigDecimal salarioAplicado = request.salario() != null ? request.salario() : cargo.getSalario();

        empleado.setDocumento(documento);
        empleado.setNombres(request.nombres().trim());
        empleado.setApellidos(request.apellidos().trim());
        empleado.setCelular(celular);
        empleado.setCorreo(request.correo() != null ? request.correo().trim() : null);
        empleado.setDireccion(request.direccion() != null ? request.direccion().trim() : null);
        empleado.setFechaNacimiento(request.fechaNacimiento());
        empleado.setCargo(cargo);
        empleado.setSalario(salarioAplicado);

        return toResponse(empleadoRepository.save(empleado));
    }

    @Transactional
    public EmpleadoResponse asignarCargo(Integer id, AsignarCargoRequest request) {
        Empleado empleado = buscarEntidad(id);
        Cargo cargo = cargoService.obtenerPorId(request.cargoId());
        empleado.setCargo(cargo);
        empleado.setSalario(request.salario() != null ? request.salario() : cargo.getSalario());
        return toResponse(empleadoRepository.save(empleado));
    }

    /**
     * RF-04: Borrado logico del empleado.
     */
    @Transactional
    public EmpleadoResponse cambiarEstadoActivo(Integer id, boolean activo) {
        Empleado empleado = buscarEntidad(id);
        empleado.setActivo(activo);
        return toResponse(empleadoRepository.save(empleado));
    }

    public EmpleadoResponse toResponse(Empleado e) {
        return new EmpleadoResponse(
                e.getIdEmpleado(),
                e.getDocumento(),
                e.getNombres(),
                e.getApellidos(),
                e.getCelular(),
                e.getCorreo(),
                e.getDireccion(),
                e.getFechaNacimiento(),
                e.getCargo().getIdCargo(),
                e.getCargo().getNombre(),
                e.getSalario(),
                e.getActivo()
        );
    }
}
