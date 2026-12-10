package com.fem.prestamos.service;

import com.fem.common.exception.BusinessException;
import com.fem.prestamos.dto.PrestamoDTOs.AfiliacionExternaDTO;
import com.fem.prestamos.dto.PrestamoDTOs.EmpleadoExternoDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Cliente REST hacia el microservicio de empleados y afiliaciones (puerto 8081).
 */
@Component
public class EmpleadosClient {

    private final RestClient restClient;

    public EmpleadosClient(@Value("${fem.services.empleados-url}") String empleadosUrl) {
        this.restClient = RestClient.builder().baseUrl(empleadosUrl).build();
    }

    public EmpleadoExternoDTO obtenerEmpleado(Integer idEmpleado) {
        try {
            return restClient.get()
                    .uri("/api/empleados/{id}", idEmpleado)
                    .retrieve()
                    .body(EmpleadoExternoDTO.class);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new BusinessException("El empleado con ID " + idEmpleado + " no existe en el sistema.", HttpStatus.NOT_FOUND);
        } catch (ResourceAccessException ex) {
            throw new BusinessException("No fue posible comunicarse con el microservicio de empleados (puerto 8081).", HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    public AfiliacionExternaDTO obtenerAfiliacionPorEmpleado(Integer idEmpleado) {
        try {
            return restClient.get()
                    .uri("/api/afiliaciones/empleado/{id}", idEmpleado)
                    .retrieve()
                    .body(AfiliacionExternaDTO.class);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new BusinessException("Solo un empleado activo y afiliado al fondo puede solicitar un préstamo (RN-02).", HttpStatus.BAD_REQUEST);
        } catch (ResourceAccessException ex) {
            throw new BusinessException("No fue posible comunicarse con el microservicio de empleados (puerto 8081).", HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    public List<AfiliacionExternaDTO> listarAfiliaciones() {
        try {
            return restClient.get()
                    .uri("/api/afiliaciones")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
        } catch (ResourceAccessException ex) {
            throw new BusinessException("No fue posible consultar las afiliaciones en el microservicio de empleados (puerto 8081).", HttpStatus.SERVICE_UNAVAILABLE);
        }
    }
}
