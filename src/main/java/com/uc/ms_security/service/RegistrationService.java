package com.uc.ms_security.service;

import com.uc.ms_security.dto.auth.RegisterRequestDTO;
import com.uc.ms_security.dto.auth.VerifiedIdentity;
import com.uc.ms_security.dto.user.CreateUserDTO;
import com.uc.ms_security.dto.user.PlayerRegistrationDTO;
import com.uc.ms_security.dto.user.ProfileType;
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
                dto.getProfileType(),
                null,
                false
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
                dto.getPlayer(),
                true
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
                player,
                true
        );
    }

    private User createUser(
            String name,
            String email,
            String rawPassword,
            AuthProvider authProvider,
            ProfileType profileType,
            PlayerRegistrationDTO player,
            boolean createBusinessProfile) {
        if (profileType == null) {
            throw new ApplicationException(
                    ErrorCase.INVALID_OPERATION,
                    "Debe elegir si se registra como FAN o PLAYER"
            );
        }
        if (createBusinessProfile) {
            BusinessProfileService.validateSelection(profileType, player);
        }

        if (userRepository.existsByEmail(email)) {
            throw new ApplicationException(
                    ErrorCase.ALREADY_EXISTS,
                    "Ya existe un usuario con este email"
            );
        }

        Role assignedRole = roleRepository
                .findByNameIgnoreCase(profileType.name())
                .orElseThrow(() -> new ApplicationException(
                        ErrorCase.INVALID_OPERATION,
                        "El rol " + profileType.name() + " no está configurado"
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
        userRole.setRole(assignedRole);
        userRoleRepository.save(userRole);

        if (createBusinessProfile) {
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