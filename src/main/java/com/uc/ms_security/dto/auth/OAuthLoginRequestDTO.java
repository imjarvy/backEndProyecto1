package com.uc.ms_security.dto.auth;

import com.uc.ms_security.dto.user.PlayerRegistrationDTO;
import com.uc.ms_security.dto.user.ProfileType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OAuthLoginRequestDTO {

    @NotBlank(message = "El token es obligatorio")
    private String idToken;

    /** Obligatorio solo cuando la cuenta aún no existe. */
    private ProfileType profileType;

    @Valid
    private PlayerRegistrationDTO player;
}
