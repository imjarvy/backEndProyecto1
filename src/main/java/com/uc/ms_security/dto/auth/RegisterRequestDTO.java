package com.uc.ms_security.dto.auth;

import com.uc.ms_security.dto.user.CreateUserDTO;
import com.uc.ms_security.dto.user.PlayerRegistrationDTO;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

/** Registro público: el usuario debe elegir si es fan o jugador. */
@Getter
@Setter
public class RegisterRequestDTO extends CreateUserDTO {

    @Valid
    private PlayerRegistrationDTO player;
}
