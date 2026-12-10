package com.fem.firmas.service;

import com.fem.common.exception.BusinessException;
import com.fem.common.exception.ResourceNotFoundException;
import com.fem.firmas.dto.FirmaDTOs.FirmaResponse;
import com.fem.firmas.dto.FirmaDTOs.SolicitarActualizacionRequest;
import com.fem.firmas.dto.FirmaDTOs.ValidarOtpRequest;
import com.fem.firmas.model.ActualizacionDatos;
import com.fem.firmas.model.Firma;
import com.fem.firmas.repository.ActualizacionDatosRepository;
import com.fem.firmas.repository.FirmaConsultaRepository;
import com.fem.firmas.repository.FirmaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Nucleo del flujo de firma digital OTP por WhatsApp y doble firma
 * (RF-13..RF-20, RF-24, RN-06..RN-08, RN-10, RN-11).
 */
@Service
public class FirmaService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final FirmaRepository firmaRepository;
    private final ActualizacionDatosRepository actualizacionRepository;
    private final FirmaConsultaRepository firmaConsultaRepository;
    private final WhatsAppService whatsAppService;
    private final PdfPrestamoService pdfPrestamoService;
    private final int expiracionMinutos;
    private final int maxIntentos;

    public FirmaService(
            FirmaRepository firmaRepository,
            ActualizacionDatosRepository actualizacionRepository,
            FirmaConsultaRepository firmaConsultaRepository,
            WhatsAppService whatsAppService,
            PdfPrestamoService pdfPrestamoService,
            @Value("${fem.otp.expiracion-minutos:10}") int expiracionMinutos,
            @Value("${fem.otp.max-intentos:3}") int maxIntentos) {
        this.firmaRepository = firmaRepository;
        this.actualizacionRepository = actualizacionRepository;
        this.firmaConsultaRepository = firmaConsultaRepository;
        this.whatsAppService = whatsAppService;
        this.pdfPrestamoService = pdfPrestamoService;
        this.expiracionMinutos = expiracionMinutos;
        this.maxIntentos = maxIntentos;
    }

    /**
     * RF-13, RF-14: Crea solicitud de actualizacion de datos en estado pendiente y envia OTP al empleado.
     */
    @Transactional
    public Map<String, Object> solicitarActualizacionDatos(SolicitarActualizacionRequest request) {
        Map<String, Object> empleado = obtenerEmpleadoActivo(request.idEmpleado());
        String celularNuevo = request.celularNuevo().trim();

        Integer otrosConMismoCelular = firmaConsultaRepository
                .contarOtrosEmpleadosConCelular(celularNuevo, request.idEmpleado());
        if (otrosConMismoCelular != null && otrosConMismoCelular > 0) {
            throw new BusinessException("El celular " + celularNuevo + " ya pertenece a otro empleado (RN-01).", HttpStatus.CONFLICT);
        }

        Integer cargoExiste = firmaConsultaRepository.contarCargosPorId(request.cargoIdNuevo());
        if (cargoExiste == null || cargoExiste == 0) {
            throw new ResourceNotFoundException("No se encontró el cargo con ID " + request.cargoIdNuevo());
        }

        ActualizacionDatos solicitud = new ActualizacionDatos();
        solicitud.setIdEmpleado(request.idEmpleado());
        solicitud.setNombresNuevo(request.nombresNuevo().trim());
        solicitud.setApellidosNuevo(request.apellidosNuevo().trim());
        solicitud.setCelularNuevo(celularNuevo);
        solicitud.setCorreoNuevo(request.correoNuevo() != null ? request.correoNuevo().trim() : null);
        solicitud.setDireccionNuevo(request.direccionNuevo() != null ? request.direccionNuevo().trim() : null);
        solicitud.setCargoIdNuevo(request.cargoIdNuevo());
        solicitud.setSalarioNuevo(request.salarioNuevo());
        solicitud.setEstado("pendiente");
        solicitud.setFechaSolicitud(LocalDateTime.now());

        ActualizacionDatos guardada = actualizacionRepository.save(solicitud);

        String celularActual = String.valueOf(empleado.get("celular"));
        String nombreActual = empleado.get("nombres") + " " + empleado.get("apellidos");

        Firma firma = crearYEnviarOtp(
                "actualizacion_datos",
                guardada.getIdActualizacion(),
                null,
                guardada.getIdActualizacion(),
                "empleado",
                celularActual,
                nombreActual
        );

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("actualizacion", guardada);
        resp.put("firma", toResponse(firma, celularActual, nombreActual));
        resp.put("mensaje", "Solicitud de actualización creada en estado 'pendiente de firma'. Se envió el código OTP por WhatsApp al celular " + celularActual + ".");
        return resp;
    }

    public List<Map<String, Object>> listarActualizaciones() {
        return firmaConsultaRepository.listarActualizaciones();
    }

    /**
     * RF-18: Envia codigo OTP al empleado para firmar el documento del prestamo.
     */
    @Transactional
    public FirmaResponse enviarOtpPrestamoEmpleado(Integer idPrestamo) {
        Map<String, Object> prestamo = obtenerPrestamoConEmpleado(idPrestamo);
        String estadoPrestamo = String.valueOf(prestamo.get("estado"));
        if ("rechazado".equalsIgnoreCase(estadoPrestamo) || "pagado".equalsIgnoreCase(estadoPrestamo)) {
            throw new BusinessException("El préstamo #" + idPrestamo + " en estado '" + estadoPrestamo + "' no admite firmas.");
        }

        Optional<Firma> yaFirmada = firmaRepository
                .findFirstByDocTipoAndReferenciaIdAndFirmanteAndEstadoOrderByIdFirmaDesc(
                        "prestamo", idPrestamo, "empleado", "firmado");
        if (yaFirmada.isPresent()) {
            throw new BusinessException("El empleado ya firmó digitalmente el préstamo #" + idPrestamo + ".");
        }

        marcarPendientesComoVencidas("prestamo", idPrestamo, "empleado");

        String celular = String.valueOf(prestamo.get("celular"));
        String nombre = String.valueOf(prestamo.get("nombre_empleado"));
        Firma firma = crearYEnviarOtp("prestamo", idPrestamo, idPrestamo, null, "empleado", celular, nombre);
        return toResponse(firma, celular, nombre);
    }

    /**
     * RF-19: Envia codigo OTP a la gerente para completar la doble firma del prestamo.
     */
    @Transactional
    public FirmaResponse enviarOtpPrestamoGerente(Integer idPrestamo) {
        obtenerPrestamoConEmpleado(idPrestamo);

        boolean empleadoYaFirmo = firmaRepository
                .findFirstByDocTipoAndReferenciaIdAndFirmanteAndEstadoOrderByIdFirmaDesc(
                        "prestamo", idPrestamo, "empleado", "firmado")
                .isPresent();
        if (!empleadoYaFirmo) {
            throw new BusinessException("Primero debe firmar el empleado antes de enviar el código OTP a la gerente.");
        }

        boolean gerenteYaFirmo = firmaRepository
                .findFirstByDocTipoAndReferenciaIdAndFirmanteAndEstadoOrderByIdFirmaDesc(
                        "prestamo", idPrestamo, "gerente", "firmado")
                .isPresent();
        if (gerenteYaFirmo) {
            throw new BusinessException("La gerente ya firmó digitalmente el préstamo #" + idPrestamo + ".");
        }

        Map<String, Object> gerente = obtenerGerente();
        marcarPendientesComoVencidas("prestamo", idPrestamo, "gerente");

        String celularGerente = String.valueOf(gerente.get("celular"));
        String nombreGerente = gerente.get("nombres") + " " + gerente.get("apellidos");
        Firma firma = crearYEnviarOtp("prestamo", idPrestamo, idPrestamo, null, "gerente", celularGerente, nombreGerente);
        return toResponse(firma, celularGerente, nombreGerente);
    }

    /**
     * RF-15, RF-16, RF-20, RN-06, RN-07, RN-08, RN-11:
     * Valida OTP; tras 3 intentos fallidos reenvia un nuevo codigo (sin rollback del intento/reenvio).
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public Map<String, Object> validarOtp(ValidarOtpRequest request) {
        Firma firma = firmaRepository.findById(request.idFirma())
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el registro de firma #" + request.idFirma()));

        if ("firmado".equalsIgnoreCase(firma.getEstado())) {
            throw new BusinessException("Esta solicitud de firma ya fue completada anteriormente.");
        }
        if ("vencido".equalsIgnoreCase(firma.getEstado())) {
            throw new BusinessException("Este código OTP ya está vencido. Solicite o utilice el nuevo código reenviado.");
        }

        LocalDateTime ahora = LocalDateTime.now();
        long segundosTranscurridos = ChronoUnit.SECONDS.between(firma.getEnviadoEl(), ahora);
        boolean vencido = segundosTranscurridos > (expiracionMinutos * 60L);
        boolean coincide = request.codigoOtp().trim().equals(firma.getCodigoOtp());

        if (vencido || !coincide) {
            int nuevosIntentos = firma.getIntentosFallidos() + 1;
            firma.setIntentosFallidos(nuevosIntentos);

            if (nuevosIntentos >= maxIntentos) {
                firma.setEstado("vencido");
                firmaRepository.save(firma);

                ContactoFirmante contacto = resolverContactoFirmante(firma);
                Firma nuevaFirma = crearYEnviarOtp(
                        firma.getDocTipo(),
                        firma.getReferenciaId(),
                        firma.getIdPrestamo(),
                        firma.getIdActualizacion(),
                        firma.getFirmante(),
                        contacto.celular(),
                        contacto.nombre()
                );

                String motivo = vencido ? "Código vencido (superó " + expiracionMinutos + " minutos)" : "Código incorrecto";
                throw new BusinessException(motivo + ". Tras " + maxIntentos + " intentos fallidos se anuló el código anterior y se reenvió un nuevo código OTP por WhatsApp (nueva firma #" + nuevaFirma.getIdFirma() + ") (RN-11).");
            }

            firmaRepository.save(firma);
            String motivo = vencido
                    ? "Código vencido (superó los " + expiracionMinutos + " minutos de vigencia)"
                    : "Código OTP incorrecto";
            throw new BusinessException(motivo + ". Intento fallido " + nuevosIntentos + " de " + maxIntentos + ".");
        }

        // Firma valida
        firma.setEstado("firmado");
        firma.setFirmadoEl(ahora);
        firmaRepository.save(firma);

        String mensajeFinal;
        if ("actualizacion_datos".equalsIgnoreCase(firma.getDocTipo())) {
            aplicarActualizacionEmpleado(firma.getReferenciaId());
            mensajeFinal = "Firma verificada. Los nuevos datos del empleado han sido aplicados exitosamente (RN-07).";
        } else {
            boolean dobleFirmaCompleta = verificarYAprobarPrestamoSiCompleto(firma.getReferenciaId());
            if (dobleFirmaCompleta) {
                mensajeFinal = "Doble firma completada (empleado y gerente). El préstamo #" + firma.getReferenciaId() + " ha quedado APROBADO (RN-08).";
            } else {
                mensajeFinal = "Firma del empleado registrada para el préstamo #" + firma.getReferenciaId() + ". Falta la firma de la gerente para aprobarlo.";
            }
        }

        ContactoFirmante contacto = resolverContactoFirmante(firma);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("firmado", true);
        result.put("mensaje", mensajeFinal);
        result.put("firma", toResponse(firma, contacto.celular(), contacto.nombre()));
        return result;
    }

    public List<FirmaResponse> listarFirmas(String docTipo, Integer referenciaId) {
        List<Firma> firmas = (docTipo != null && !docTipo.isBlank() && referenciaId != null)
                ? firmaRepository.findByDocTipoAndReferenciaIdOrderByIdFirmaAsc(docTipo, referenciaId)
                : firmaRepository.findAllByOrderByIdFirmaDesc();

        return firmas.stream().map(f -> {
            ContactoFirmante c = resolverContactoFirmanteSeguro(f);
            return toResponse(f, c.celular(), c.nombre());
        }).toList();
    }

    /**
     * RF-17: Documento completo del prestamo con datos, plan de pagos y estado de firmas.
     */
    public Map<String, Object> obtenerDocumentoPrestamo(Integer idPrestamo) {
        Map<String, Object> prestamo = obtenerPrestamoConEmpleado(idPrestamo);
        List<Map<String, Object>> planPagos = firmaConsultaRepository.obtenerPlanPagos(idPrestamo);
        List<FirmaResponse> firmas = listarFirmas("prestamo", idPrestamo);

        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("prestamo", prestamo);
        doc.put("planPagos", planPagos);
        doc.put("firmas", firmas);
        return doc;
    }

    /**
     * RF-24: Exporta el documento del prestamo firmado en PDF (solo si tiene las DOS firmas).
     */
    public byte[] exportarPdfPrestamo(Integer idPrestamo) {
        Map<String, Object> prestamo = obtenerPrestamoConEmpleado(idPrestamo);

        Firma firmaEmp = firmaRepository
                .findFirstByDocTipoAndReferenciaIdAndFirmanteAndEstadoOrderByIdFirmaDesc(
                        "prestamo", idPrestamo, "empleado", "firmado")
                .orElseThrow(() -> new BusinessException("El préstamo #" + idPrestamo + " aún no tiene la firma del empleado (RF-24 / RN-08)."));

        Firma firmaGer = firmaRepository
                .findFirstByDocTipoAndReferenciaIdAndFirmanteAndEstadoOrderByIdFirmaDesc(
                        "prestamo", idPrestamo, "gerente", "firmado")
                .orElseThrow(() -> new BusinessException("El préstamo #" + idPrestamo + " aún no tiene la firma de la gerente (RF-24 / RN-08)."));

        List<Map<String, Object>> planPagos = firmaConsultaRepository.obtenerPlanPagos(idPrestamo);

        Map<String, Object> gerente = obtenerGerente();

        Map<String, Object> datosFirmaEmp = Map.of(
                "nombre", prestamo.get("nombre_empleado"),
                "documento", prestamo.get("documento"),
                "firmado_el", firmaEmp.getFirmadoEl(),
                "codigo_otp", firmaEmp.getCodigoOtp()
        );

        Map<String, Object> datosFirmaGer = Map.of(
                "nombre", gerente.get("nombres") + " " + gerente.get("apellidos"),
                "documento", gerente.get("documento"),
                "firmado_el", firmaGer.getFirmadoEl(),
                "codigo_otp", firmaGer.getCodigoOtp()
        );

        return pdfPrestamoService.generarPagarePdf(prestamo, planPagos, datosFirmaEmp, datosFirmaGer);
    }

    private Firma crearYEnviarOtp(
            String docTipo,
            Integer referenciaId,
            Integer idPrestamo,
            Integer idActualizacion,
            String firmante,
            String celular,
            String nombreDestinatario) {

        String otp = String.format("%06d", RANDOM.nextInt(1_000_000));

        Firma firma = new Firma();
        firma.setDocTipo(docTipo);
        firma.setReferenciaId(referenciaId);
        firma.setIdPrestamo(idPrestamo);
        firma.setIdActualizacion(idActualizacion);
        firma.setFirmante(firmante);
        firma.setCodigoOtp(otp);
        firma.setIntentosFallidos(0);
        firma.setEnviadoEl(LocalDateTime.now());
        firma.setEstado("pendiente");

        Firma guardada = firmaRepository.save(firma);
        whatsAppService.enviarCodigoOtp(celular, nombreDestinatario + " (" + firmante + ")", docTipo, referenciaId, otp);
        return guardada;
    }

    private void marcarPendientesComoVencidas(String docTipo, Integer referenciaId, String firmante) {
        List<Firma> firmas = firmaRepository.findByDocTipoAndReferenciaIdOrderByIdFirmaAsc(docTipo, referenciaId);
        for (Firma f : firmas) {
            if (firmante.equalsIgnoreCase(f.getFirmante()) && "pendiente".equalsIgnoreCase(f.getEstado())) {
                f.setEstado("vencido");
                firmaRepository.save(f);
            }
        }
    }

    private void aplicarActualizacionEmpleado(Integer idActualizacion) {
        ActualizacionDatos act = actualizacionRepository.findById(idActualizacion)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la solicitud de actualización #" + idActualizacion));

        act.setEstado("firmado");
        actualizacionRepository.save(act);

        firmaConsultaRepository.actualizarEmpleado(act);
    }

    private boolean verificarYAprobarPrestamoSiCompleto(Integer idPrestamo) {
        boolean empFirmo = firmaRepository
                .findFirstByDocTipoAndReferenciaIdAndFirmanteAndEstadoOrderByIdFirmaDesc(
                        "prestamo", idPrestamo, "empleado", "firmado")
                .isPresent();
        boolean gerFirmo = firmaRepository
                .findFirstByDocTipoAndReferenciaIdAndFirmanteAndEstadoOrderByIdFirmaDesc(
                        "prestamo", idPrestamo, "gerente", "firmado")
                .isPresent();

        if (empFirmo && gerFirmo) {
            firmaConsultaRepository.aprobarPrestamoSolicitado(idPrestamo);
            return true;
        }
        return false;
    }

    private Map<String, Object> obtenerEmpleadoActivo(Integer idEmpleado) {
        List<Map<String, Object>> rows = firmaConsultaRepository.buscarEmpleado(idEmpleado);
        if (rows.isEmpty()) {
            throw new ResourceNotFoundException("No se encontró el empleado con ID " + idEmpleado);
        }
        Map<String, Object> emp = rows.get(0);
        Object activoVal = emp.get("activo");
        boolean estaActivo = Boolean.TRUE.equals(activoVal) || (activoVal instanceof Number n && n.intValue() == 1);
        if (!estaActivo) {
            throw new BusinessException("El empleado se encuentra inactivo.");
        }
        return emp;
    }

    private Map<String, Object> obtenerPrestamoConEmpleado(Integer idPrestamo) {
        List<Map<String, Object>> rows = firmaConsultaRepository.buscarPrestamoConEmpleado(idPrestamo);
        if (rows.isEmpty()) {
            throw new ResourceNotFoundException("No se encontró el préstamo #" + idPrestamo);
        }
        return rows.get(0);
    }

    private Map<String, Object> obtenerGerente() {
        List<Map<String, Object>> rows = firmaConsultaRepository.buscarGerenteActiva();
        if (rows.isEmpty()) {
            throw new BusinessException("No hay una gerente activa configurada en el catálogo de empleados.");
        }
        return rows.get(0);
    }

    private record ContactoFirmante(String celular, String nombre) {}

    private ContactoFirmante resolverContactoFirmante(Firma firma) {
        if ("gerente".equalsIgnoreCase(firma.getFirmante())) {
            Map<String, Object> gerente = obtenerGerente();
            return new ContactoFirmante(
                    String.valueOf(gerente.get("celular")),
                    gerente.get("nombres") + " " + gerente.get("apellidos")
            );
        }
        if ("actualizacion_datos".equalsIgnoreCase(firma.getDocTipo())) {
            List<Map<String, Object>> rows = firmaConsultaRepository
                    .buscarContactoActualizacion(firma.getReferenciaId());
            if (!rows.isEmpty()) {
                return new ContactoFirmante(String.valueOf(rows.get(0).get("celular")), String.valueOf(rows.get(0).get("nombre")));
            }
        } else {
            List<Map<String, Object>> rows = firmaConsultaRepository
                    .buscarContactoPrestamo(firma.getReferenciaId());
            if (!rows.isEmpty()) {
                return new ContactoFirmante(String.valueOf(rows.get(0).get("celular")), String.valueOf(rows.get(0).get("nombre")));
            }
        }
        return new ContactoFirmante("-", "Firmante");
    }

    private ContactoFirmante resolverContactoFirmanteSeguro(Firma f) {
        try {
            return resolverContactoFirmante(f);
        } catch (Exception ex) {
            return new ContactoFirmante("-", f.getFirmante());
        }
    }

    private FirmaResponse toResponse(Firma f, String celular, String nombre) {
        return new FirmaResponse(
                f.getIdFirma(),
                f.getDocTipo(),
                f.getReferenciaId(),
                f.getFirmante(),
                f.getIntentosFallidos(),
                f.getEnviadoEl(),
                f.getFirmadoEl(),
                f.getEstado(),
                celular,
                nombre
        );
    }
}
