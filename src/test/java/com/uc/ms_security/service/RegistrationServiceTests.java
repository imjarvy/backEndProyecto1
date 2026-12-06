package com.uc.ms_security.service;

import com.uc.ms_security.dto.user.CreateUserDTO;
import com.uc.ms_security.dto.user.ProfileType;
import com.uc.ms_security.entity.Role;
import com.uc.ms_security.entity.User;
import com.uc.ms_security.entity.UserRole;
import com.uc.ms_security.mapper.UserMapper;
import com.uc.ms_security.repository.RoleRepository;
import com.uc.ms_security.repository.UserRepository;
import com.uc.ms_security.repository.UserRoleRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationServiceTests {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final UserRoleRepository userRoleRepository =
            mock(UserRoleRepository.class);
    private final UserMapper userMapper = mock(UserMapper.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final BusinessProfileService businessProfileService =
            mock(BusinessProfileService.class);

    @Test
    void registerAssignsFanRoleWhenFanProfileIsSelected() {
        assertAssignedRole(ProfileType.FAN, "FAN");
    }

    @Test
    void registerAssignsPlayerRoleWhenPlayerProfileIsSelected() {
        assertAssignedRole(ProfileType.PLAYER, "PLAYER");
    }

    private void assertAssignedRole(
            ProfileType profileType,
            String expectedRoleName) {
        CreateUserDTO dto = new CreateUserDTO();
        dto.setName("Ana");
        dto.setEmail("ana@example.com");
        dto.setPassword("ClaveSegura123!");
        dto.setProfileType(profileType);

        Role role = new Role();
        role.setId(7L);
        role.setName(expectedRoleName);
        User user = new User();

        when(userRepository.existsByEmail(dto.getEmail())).thenReturn(false);
        when(roleRepository.findByNameIgnoreCase(expectedRoleName))
                .thenReturn(Optional.of(role));
        when(passwordEncoder.encode(dto.getPassword())).thenReturn("encoded");
        when(userMapper.toEntity(any(CreateUserDTO.class), eq("encoded")))
                .thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);

        RegistrationService service = new RegistrationService(
                userRepository,
                roleRepository,
                userRoleRepository,
                userMapper,
                passwordEncoder,
                businessProfileService
        );
        service.register(dto);

        ArgumentCaptor<UserRole> userRoleCaptor =
                ArgumentCaptor.forClass(UserRole.class);
        verify(userRoleRepository).save(userRoleCaptor.capture());
        assertSame(user, userRoleCaptor.getValue().getUser());
        assertSame(role, userRoleCaptor.getValue().getRole());
        verify(businessProfileService, never()).createProfile(
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }
}
