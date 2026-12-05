package com.uc.ms_security.service;

import com.uc.ms_security.dto.auth.VerifiedIdentity;
import com.uc.ms_security.dto.auth.RegisterRequestDTO;
import com.uc.ms_security.dto.user.PlayerRegistrationDTO;
import com.uc.ms_security.dto.user.ProfileType;
import com.uc.ms_security.dto.user.CreateUserDTO;
import com.uc.ms_security.entity.AuthProvider;
import com.uc.ms_security.entity.Role;
import com.uc.ms_security.entity.User;
import com.uc.ms_security.entity.UserRole;
import com.uc.ms_security.exception.ApplicationException;
import com.uc.ms_security.exception.ErrorCase;
import com.uc.ms_security.mapper.UserMapper;
import com.uc.ms_security.repository.RoleRepository;
import com.uc.ms_security.repository.UserRepository;
import com.uc.ms_security.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private static final String CONSULTANT_ROLE = "CONSULTOR";
    private static final int MAX_NAME_LENGTH = 100;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final BusinessProfileService businessProfileService;

    /** Alta administrativa: crea la cuenta sin perfil de negocio. */
    @Transactional
    public User register(CreateUserDTO dto) {
        return createUser(
                dto.getName(),
                dto.getEmail(),
                dto.getPassword(),
                AuthProvider.LOCAL_PASSWORD,
                null,
                null
        );
    }

    @Transactional
    public User register(RegisterRequestDTO dto) {
        return createUser(
                dto.getName(),
                dto.getEmail(),
                dto.getPassword(),
                AuthProvider.LOCAL_PASSWORD,
                dto.getProfileType(),
                dto.getPlayer()
        );
    }

    @Transactional
    public User register(
            VerifiedIdentity identity,
            ProfileType profileType,
            PlayerRegistrationDTO player) {
        return createUser(
                resolveName(identity),
                identity.email(),
                UUID.randomUUID().toString(),
                AuthProvider.fromFirebaseProvider(identity.provider()),
                profileType,
                player
        );
    }

    private User createUser(
            String name,
            String email,
            String rawPassword,
            AuthProvider authProvider,
            ProfileType profileType,
            PlayerRegistrationDTO player) {
        boolean requiresProfile = authProvider != AuthProvider.LOCAL_PASSWORD
                || profileType != null || player != null;
        if (requiresProfile) {
            BusinessProfileService.validateSelection(profileType, player);
        }

        if (userRepository.existsByEmail(email)) {
            throw new ApplicationException(
                    ErrorCase.ALREADY_EXISTS,
                    "Ya existe un usuario con este email"
            );
        }

        Role consultantRole = roleRepository
                .findByNameIgnoreCase(CONSULTANT_ROLE)
                .orElseThrow(() -> new ApplicationException(
                        ErrorCase.INVALID_OPERATION,
                        "El rol CONSULTOR no está configurado"
                ));

        CreateUserDTO dto = new CreateUserDTO();
        dto.setName(name);
        dto.setEmail(email);
        dto.setPassword(rawPassword);

        User user = userMapper.toEntity(
                dto,
                passwordEncoder.encode(rawPassword)
        );
        user.setAuthProvider(authProvider);
        User savedUser = userRepository.save(user);

        UserRole userRole = new UserRole();
        userRole.setUser(savedUser);
        userRole.setRole(consultantRole);
        userRoleRepository.save(userRole);

        if (profileType != null) {
            businessProfileService.createProfile(
                    savedUser.getId(),
                    name,
                    email,
                    profileType,
                    player
            );
        }

        return savedUser;
    }

    private String resolveName(VerifiedIdentity identity) {
        String name = StringUtils.hasText(identity.name())
                ? identity.name().trim()
                : identity.email().substring(0, identity.email().indexOf('@'));

        return name.length() <= MAX_NAME_LENGTH
                ? name
                : name.substring(0, MAX_NAME_LENGTH);
    }
}
