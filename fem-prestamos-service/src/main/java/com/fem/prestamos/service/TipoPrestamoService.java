package com.fem.prestamos.service;

import com.fem.common.exception.BusinessException;
import com.fem.common.exception.ResourceNotFoundException;
import com.fem.prestamos.dto.PrestamoDTOs.TipoPrestamoRequest;
import com.fem.prestamos.model.TipoPrestamo;
import com.fem.prestamos.repository.TipoPrestamoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Parametrizacion de tipos de prestamo (RF-08).
 */
@Service
public class TipoPrestamoService {

    private final TipoPrestamoRepository tipoPrestamoRepository;

    public TipoPrestamoService(TipoPrestamoRepository tipoPrestamoRepository) {
        this.tipoPrestamoRepository = tipoPrestamoRepository;
    }

    public List<TipoPrestamo> listarTodos() {
        return tipoPrestamoRepository.findAll();
    }

    public TipoPrestamo obtenerPorId(Integer id) {
        return tipoPrestamoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el tipo de préstamo con ID " + id));
    }

    @Transactional
    public TipoPrestamo crear(TipoPrestamoRequest request) {
        String nombre = request.nombre().trim();
        if (tipoPrestamoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BusinessException("Ya existe un tipo de préstamo llamado '" + nombre + "'.", HttpStatus.CONFLICT);
        }
        TipoPrestamo tipo = new TipoPrestamo();
        tipo.setNombre(nombre);
        tipo.setMontoMax(request.montoMax());
        tipo.setPlazoMax(request.plazoMax());
        tipo.setTasa(request.tasa());
        return tipoPrestamoRepository.save(tipo);
    }

    @Transactional
    public TipoPrestamo actualizar(Integer id, TipoPrestamoRequest request) {
        TipoPrestamo tipo = obtenerPorId(id);
        tipo.setNombre(request.nombre().trim());
        tipo.setMontoMax(request.montoMax());
        tipo.setPlazoMax(request.plazoMax());
        tipo.setTasa(request.tasa());
        return tipoPrestamoRepository.save(tipo);
    }
}
