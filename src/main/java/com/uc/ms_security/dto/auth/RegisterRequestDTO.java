package com.uc.ms_security.dto.auth;

import com.uc.ms_security.dto.user.CreateUserDTO;
import com.uc.ms_security.dto.user.PlayerRegistrationDTO;
import com.uc.ms_security.dto.user.ProfileType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** Registro público: el usuario debe elegir si es fan o jugador. */
@Getter
@Setter
public class RegisterRequestDTO extends CreateUserDTO {

    @NotNull(message = "Debe elegir si se registra como FAN o PLAYER")
    private ProfileType profileType;

    @Valid
    private PlayerRegistrationDTO player;
}
