package com.uc.ms_security.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** Datos adicionales que el negocio exige para crear un jugador. */
@Getter
@Setter
public class PlayerRegistrationDTO {

    @NotBlank(message = "El apellido del jugador es obligatorio")
    @Size(max = 100, message = "El apellido no puede superar 100 caracteres")
    private String lastName;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @Past(message = "La fecha de nacimiento debe estar en el pasado")
    private LocalDate birthDate;

    @NotBlank(message = "El género es obligatorio")
    @Pattern(
            regexp = "MALE|FEMALE|OTHER|PREFER_NOT_TO_SAY",
            message = "El género debe ser MALE, FEMALE, OTHER o PREFER_NOT_TO_SAY"
    )
    private String gender;

    @NotBlank(message = "La identificación es obligatoria")
    @Size(max = 30, message = "La identificación no puede superar 30 caracteres")
    private String identification;
}
