package com.uc.ms_security.service;

import com.uc.ms_security.dto.auth.RegisterRequestDTO;
import com.uc.ms_security.dto.user.PlayerRegistrationDTO;
import com.uc.ms_security.dto.user.ProfileType;
import com.uc.ms_security.entity.Role;
import com.uc.ms_security.entity.User;
import com.uc.ms_security.exception.ApplicationException;
import com.uc.ms_security.mapper.UserMapper;
import com.uc.ms_security.repository.RoleRepository;
import com.uc.ms_security.repository.UserRepository;
import com.uc.ms_security.repository.UserRoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationServiceProfileTests {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final UserRoleRepository userRoleRepository =
            mock(UserRoleRepository.class);
    private final UserMapper userMapper = mock(UserMapper.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final BusinessProfileService business =
            mock(BusinessProfileService.class);
    private final RegistrationService service = new RegistrationService(
            userRepository,
            roleRepository,
            userRoleRepository,
            userMapper,
            passwordEncoder,
            business
    );

    private RegisterRequestDTO request(
            ProfileType type,
            PlayerRegistrationDTO player) {
        RegisterRequestDTO dto = new RegisterRequestDTO();
        dto.setName("Ana");
        dto.setEmail("ana@example.com");
        dto.setPassword("Password1!");
        dto.setProfileType(type);
        dto.setPlayer(player);
        return dto;
    }

    @Test
    void rejectsRegistrationWithoutProfileType() {
        assertThrows(
                ApplicationException.class,
                () -> service.register(request(null, null))
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsPlayerRegistrationWithoutPlayerData() {
        assertThrows(
                ApplicationException.class,
                () -> service.register(request(ProfileType.PLAYER, null))
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void createsTheChosenProfileAfterSavingTheUser() {
        User user = new User();
        user.setId(8L);
        when(roleRepository.findByNameIgnoreCase("CONSULTOR"))
                .thenReturn(Optional.of(new Role()));
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userMapper.toEntity(any(), any())).thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);

        service.register(request(ProfileType.FAN, null));

        verify(business).createProfile(
                8L, "Ana", "ana@example.com", ProfileType.FAN, null
        );
    }

    @Test
    void passesPlayerDataToTheBusinessService() {
        User user = new User();
        user.setId(9L);
        PlayerRegistrationDTO player = new PlayerRegistrationDTO();
        player.setLastName("Pérez");
        player.setBirthDate(LocalDate.of(2000, 1, 1));
        player.setGender("FEMALE");
        player.setIdentification("ID-9");
        when(roleRepository.findByNameIgnoreCase("CONSULTOR"))
                .thenReturn(Optional.of(new Role()));
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userMapper.toEntity(any(), any())).thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);

        service.register(request(ProfileType.PLAYER, player));

        verify(business).createProfile(
                9L, "Ana", "ana@example.com", ProfileType.PLAYER, player
        );
    }
}
