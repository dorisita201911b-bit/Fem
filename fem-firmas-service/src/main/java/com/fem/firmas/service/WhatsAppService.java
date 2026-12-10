package com.fem.firmas.service;

import com.fem.firmas.dto.FirmaDTOs.WhatsAppMensajeDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Servicio de envio de codigos OTP por WhatsApp (Anexo A).
 * Soporta modo simulado (por defecto) y proveedores reales (CallMeBot, Meta Cloud API, Twilio).
 */
@Service
public class WhatsAppService {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppService.class);

    private final String provider;
    private final String callmebotApiKey;
    private final String metaPhoneNumberId;
    private final String metaToken;
    private final String twilioAccountSid;
    private final String twilioAuthToken;
    private final String twilioFromNumber;
    private final RestClient restClient;
    private final Deque<WhatsAppMensajeDTO> historialMensajes = new ConcurrentLinkedDeque<>();

    public WhatsAppService(
            @Value("${fem.whatsapp.provider:simulated}") String provider,
            @Value("${fem.whatsapp.callmebot.api-key:}") String callmebotApiKey,
            @Value("${fem.whatsapp.meta.phone-number-id:}") String metaPhoneNumberId,
            @Value("${fem.whatsapp.meta.token:}") String metaToken,
            @Value("${fem.whatsapp.twilio.account-sid:}") String twilioAccountSid,
            @Value("${fem.whatsapp.twilio.auth-token:}") String twilioAuthToken,
            @Value("${fem.whatsapp.twilio.from-number:whatsapp:+14155238886}") String twilioFromNumber) {
        this.provider = provider == null ? "simulated" : provider.trim().toLowerCase();
        this.callmebotApiKey = callmebotApiKey;
        this.metaPhoneNumberId = metaPhoneNumberId;
        this.metaToken = metaToken;
        this.twilioAccountSid = twilioAccountSid;
        this.twilioAuthToken = twilioAuthToken;
        this.twilioFromNumber = twilioFromNumber;
        this.restClient = RestClient.create();
    }

    public void enviarCodigoOtp(String celular, String destinatario, String docTipo, Integer referenciaId, String codigoOtp) {
        String mensaje = "Su codigo FEM es: " + codigoOtp + " (valido por 10 minutos).";
        String telefonoNormalizado = normalizarTelefonoColombia(celular);

        switch (provider) {
            case "callmebot" -> enviarCallMeBot(telefonoNormalizado, mensaje);
            case "meta" -> enviarMetaCloudApi(telefonoNormalizado, mensaje);
            case "twilio" -> enviarTwilioSandbox(telefonoNormalizado, mensaje);
            default -> log.info("[WHATSAPP SIMULADO] Para: {} ({}) | Doc: {} #{} | {}",
                    destinatario, telefonoNormalizado, docTipo, referenciaId, mensaje);
        }

        // En modo simulado mostramos el mensaje completo para pruebas y evidencia del taller;
        // en proveedores reales enmascaramos el codigo en el historial web.
        String mensajeHistorial = "simulated".equals(provider)
                ? mensaje
                : "Su codigo FEM es: ****** (enviado por " + provider + ")";

        historialMensajes.addFirst(new WhatsAppMensajeDTO(
                LocalDateTime.now(),
                telefonoNormalizado,
                destinatario,
                docTipo,
                referenciaId,
                mensajeHistorial,
                provider
        ));
        while (historialMensajes.size() > 50) {
            historialMensajes.removeLast();
        }
    }

    public List<WhatsAppMensajeDTO> obtenerHistorialReciente() {
        return new ArrayList<>(historialMensajes);
    }

    private void enviarCallMeBot(String phone, String text) {
        if (callmebotApiKey == null || callmebotApiKey.isBlank()) {
            log.warn("WHATSAPP_PROVIDER=callmebot pero CALLMEBOT_API_KEY no está configurada; registrando en log.");
            return;
        }
        String url = "https://api.callmebot.com/whatsapp.php?phone=" + phone
                + "&text=" + URLEncoder.encode(text, StandardCharsets.UTF_8)
                + "&apikey=" + URLEncoder.encode(callmebotApiKey, StandardCharsets.UTF_8);
        restClient.get().uri(url).retrieve().toBodilessEntity();
    }

    private void enviarMetaCloudApi(String phone, String text) {
        if (metaPhoneNumberId == null || metaPhoneNumberId.isBlank() || metaToken == null || metaToken.isBlank()) {
            log.warn("WHATSAPP_PROVIDER=meta sin credenciales META_PHONE_NUMBER_ID/META_WHATSAPP_TOKEN.");
            return;
        }
        Map<String, Object> payload = Map.of(
                "messaging_product", "whatsapp",
                "to", phone,
                "type", "text",
                "text", Map.of("body", text)
        );
        restClient.post()
                .uri("https://graph.facebook.com/v21.0/" + metaPhoneNumberId + "/messages")
                .header("Authorization", "Bearer " + metaToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    private void enviarTwilioSandbox(String phone, String text) {
        if (twilioAccountSid == null || twilioAccountSid.isBlank() || twilioAuthToken == null || twilioAuthToken.isBlank()) {
            log.warn("WHATSAPP_PROVIDER=twilio sin credenciales TWILIO_ACCOUNT_SID/TWILIO_AUTH_TOKEN.");
            return;
        }
        String auth = Base64.getEncoder().encodeToString((twilioAccountSid + ":" + twilioAuthToken).getBytes(StandardCharsets.UTF_8));
        String body = "From=" + URLEncoder.encode(twilioFromNumber, StandardCharsets.UTF_8)
                + "&To=" + URLEncoder.encode("whatsapp:+" + phone, StandardCharsets.UTF_8)
                + "&Body=" + URLEncoder.encode(text, StandardCharsets.UTF_8);
        restClient.post()
                .uri("https://api.twilio.com/2010-04-01/Accounts/" + twilioAccountSid + "/Messages.json")
                .header("Authorization", "Basic " + auth)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    private String normalizarTelefonoColombia(String celular) {
        String digitos = celular.replaceAll("\\D", "");
        if (digitos.length() == 10 && digitos.startsWith("3")) {
            return "57" + digitos;
        }
        return digitos;
    }
}
