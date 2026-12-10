package com.fem.empleados.service;

import com.fem.empleados.exception.BusinessException;
import com.fem.empleados.exception.ResourceNotFoundException;
import com.fem.empleados.dto.EmpleadoDTOs.CargoRequest;
import com.fem.empleados.model.Cargo;
import com.fem.empleados.repository.CargoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CargoService {

    private final CargoRepository cargoRepository;

    public CargoService(CargoRepository cargoRepository) {
        this.cargoRepository = cargoRepository;
    }

    public List<Cargo> listarTodos() {
        return cargoRepository.findAll();
    }

    public Cargo obtenerPorId(Integer id) {
        return cargoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el cargo con ID " + id));
    }

    @Transactional
    public Cargo crear(CargoRequest request) {
        String nombreLimpio = request.nombre().trim();
        if (cargoRepository.existsByNombreIgnoreCase(nombreLimpio)) {
            throw new BusinessException("Ya existe un cargo registrado con el nombre '" + nombreLimpio + "'.", HttpStatus.CONFLICT);
        }
        Cargo cargo = new Cargo();
        cargo.setNombre(nombreLimpio);
        cargo.setSalario(request.salario());
        return cargoRepository.save(cargo);
    }
}
