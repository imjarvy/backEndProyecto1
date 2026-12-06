package com.uc.ms_security.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.uc.ms_security.dto.user.PlayerRegistrationDTO;
import com.uc.ms_security.dto.user.ProfileType;
import com.uc.ms_security.exception.ApplicationException;
import com.uc.ms_security.exception.ErrorCase;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;

/** Crea en el negocio el perfil (fan o jugador) elegido al registrarse. */
@Service
@RequiredArgsConstructor
public class BusinessProfileService {

    private static final Logger logger =
            LoggerFactory.getLogger(BusinessProfileService.class);

    private final RestClient.Builder restClientBuilder;

    @Value("${business.base-url:http://localhost:3000}")
    private String baseUrl;

    @Value("${business.service-token:}")
    private String serviceToken;

    public void createProfile(
            Long userId,
            String name,
            String email,
            ProfileType profileType,
            PlayerRegistrationDTO player) {
        validateSelection(profileType, player);
        if (!StringUtils.hasText(serviceToken)) {
            logger.error("Business profile was not created: "
                    + "BUSINESS_SERVICE_TOKEN is not configured");
            throw unavailable(null);
        }

        PlayerBody playerBody = profileType == ProfileType.PLAYER
                ? new PlayerBody(
                        name,
                        player.getLastName(),
                        player.getBirthDate(),
                        player.getGender(),
                        email,
                        player.getIdentification())
                : null;

        try {
            client()
                    .post()
                    .uri("/api/internal/profiles")
                    .header("X-Service-Token", serviceToken)
                    .body(new ProfileBody(userId, profileType, playerBody))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            logger.error("Business service rejected profile creation "
                    + "with HTTP {}", exception.getStatusCode().value());
            if (exception.getStatusCode().isSameCodeAs(HttpStatus.CONFLICT)) {
                throw new ApplicationException(
                        ErrorCase.ALREADY_EXISTS,
                        "Ya existe un jugador con ese correo o identificación"
                );
            }
            if (exception.getStatusCode().isSameCodeAs(HttpStatus.BAD_REQUEST)) {
                throw new ApplicationException(
                        ErrorCase.INVALID_OPERATION,
                        "Los datos del perfil no son válidos"
                );
            }
            throw unavailable(exception);
        } catch (RestClientException exception) {
            logger.error("Business service transport failed ({})",
                    exception.getClass().getSimpleName());
            throw unavailable(exception);
        }
    }

    public static void validateSelection(
            ProfileType profileType,
            PlayerRegistrationDTO player) {
        if (profileType == null) {
            throw new ApplicationException(
                    ErrorCase.INVALID_OPERATION,
                    "Debe elegir si se registra como FAN o PLAYER"
            );
        }
        if (profileType == ProfileType.PLAYER && player == null) {
            throw new ApplicationException(
                    ErrorCase.INVALID_OPERATION,
                    "Los datos del jugador son obligatorios"
            );
        }
    }

    private RestClient client() {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        return restClientBuilder.clone()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    private ApplicationException unavailable(Exception cause) {
        ApplicationException exception = new ApplicationException(
                ErrorCase.INVALID_OPERATION,
                "El servicio de negocio no está disponible"
        );
        if (cause != null) {
            exception.initCause(cause);
        }
        return exception;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record ProfileBody(
            Long userId,
            ProfileType profileType,
            PlayerBody player) {
    }

    private record PlayerBody(
            String name,
            String lastName,
            LocalDate birthDate,
            String gender,
            String email,
            String identification) {
    }
}
