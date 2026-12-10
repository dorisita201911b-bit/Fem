package com.fem.portal.controller;

import com.fem.common.exception.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;

/**
 * Puerta de enlace (API Gateway) del portal web hacia los 3 microservicios FEM (:8081, :8082, :8083).
 */
@RestController
public class ApiGatewayController {

    private final RestClient restClient;
    private final String empleadosUrl;
    private final String prestamosUrl;
    private final String firmasUrl;

    public ApiGatewayController(
            @Value("${fem.services.empleados-url}") String empleadosUrl,
            @Value("${fem.services.prestamos-url}") String prestamosUrl,
            @Value("${fem.services.firmas-url}") String firmasUrl) {
        this.restClient = RestClient.create();
        this.empleadosUrl = empleadosUrl;
        this.prestamosUrl = prestamosUrl;
        this.firmasUrl = firmasUrl;
    }

    @RequestMapping({
            "/api/cargos", "/api/cargos/**",
            "/api/empleados", "/api/empleados/**",
            "/api/afiliaciones", "/api/afiliaciones/**"
    })
    public ResponseEntity<?> proxyEmpleados(HttpServletRequest request, @RequestBody(required = false) byte[] body) {
        return forward(empleadosUrl, "empleados (8081)", request, body);
    }

    @RequestMapping({
            "/api/tipos-prestamo", "/api/tipos-prestamo/**",
            "/api/prestamos", "/api/prestamos/**",
            "/api/nomina", "/api/nomina/**"
    })
    public ResponseEntity<?> proxyPrestamos(HttpServletRequest request, @RequestBody(required = false) byte[] body) {
        return forward(prestamosUrl, "préstamos (8082)", request, body);
    }

    @RequestMapping({
            "/api/firmas", "/api/firmas/**",
            "/api/actualizaciones", "/api/actualizaciones/**"
    })
    public ResponseEntity<?> proxyFirmas(HttpServletRequest request, @RequestBody(required = false) byte[] body) {
        return forward(firmasUrl, "firmas OTP (8083)", request, body);
    }

    private ResponseEntity<?> forward(String baseUrl, String serviceName, HttpServletRequest request, byte[] body) {
        String query = request.getQueryString();
        String targetUrl = baseUrl + request.getRequestURI() + (query != null ? "?" + query : "");
        HttpMethod method = HttpMethod.valueOf(request.getMethod());

        try {
            RestClient.RequestBodySpec spec = restClient.method(method).uri(targetUrl);
            if (body != null && body.length > 0) {
                MediaType ct = request.getContentType() != null
                        ? MediaType.parseMediaType(request.getContentType())
                        : MediaType.APPLICATION_JSON;
                spec.contentType(ct).body(body);
            }

            return spec.exchange((clientReq, clientRes) -> {
                byte[] responseBytes = clientRes.getBody().readAllBytes();
                HttpHeaders headers = new HttpHeaders();
                if (clientRes.getHeaders().getContentType() != null) {
                    headers.setContentType(clientRes.getHeaders().getContentType());
                }
                String contentDisposition = clientRes.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
                if (contentDisposition != null) {
                    headers.set(HttpHeaders.CONTENT_DISPOSITION, contentDisposition);
                }
                return ResponseEntity.status(clientRes.getStatusCode()).headers(headers).body(responseBytes);
            });
        } catch (ResourceAccessException ex) {
            ErrorResponse error = new ErrorResponse(
                    LocalDateTime.now(),
                    HttpStatus.SERVICE_UNAVAILABLE.value(),
                    "Service Unavailable",
                    "El microservicio de " + serviceName + " no está disponible. Verifique que esté ejecutándose.",
                    request.getRequestURI()
            );
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
        }
    }
}
