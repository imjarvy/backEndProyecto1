package com.uc.ms_security.service;

import com.uc.ms_security.dto.user.InternalUserLookupResponseDTO;
import com.uc.ms_security.dto.user.InternalChatUserResponseDTO;
import com.uc.ms_security.dto.user.ProfileType;
import com.uc.ms_security.entity.Role;
import com.uc.ms_security.entity.User;
import com.uc.ms_security.entity.UserRole;
import com.uc.ms_security.exception.ApplicationException;
import com.uc.ms_security.exception.ErrorCase;
import com.uc.ms_security.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InternalUserLookupServiceTests {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private InternalUserLookupService service;

    @Test
    void lookupReturnsFanProfileAndLongUserId() {
        Long userId = 9_007_199_254_740_993L;
        when(userRepository.findByEmail("FAN@EXAMPLE.COM"))
                .thenReturn(Optional.of(userWithRoles(userId, "FAN", "ADMIN")));

        InternalUserLookupResponseDTO result =
                service.lookupByEmail("  FAN@EXAMPLE.COM  ");

        assertEquals(userId, result.userId());
        assertEquals(ProfileType.FAN, result.profileType());
        assertEquals("Test User", result.name());
        verify(userRepository).findByEmail("FAN@EXAMPLE.COM");
    }

    @Test
    void lookupNamesReturnsOnlyUsersWithChatRoles() {
        User fan = userWithRoles(41L, "FAN", "ADMIN");
        fan.setName("Fan Name");
        User administrator = userWithRoles(42L, "ADMIN");
        administrator.setName("Administrator");
        when(userRepository.findWithRolesByIdIn(List.of(41L, 42L)))
                .thenReturn(List.of(fan, administrator));

        assertEquals(
                List.of(new InternalChatUserResponseDTO(41L, "Fan Name")),
                service.lookupChatUsersByIds(List.of(41L, 42L, 41L))
        );
        verify(userRepository).findWithRolesByIdIn(List.of(41L, 42L));
    }

    @Test
    void lookupReturnsPlayerProfile() {
        when(userRepository.findByEmail("player@example.com"))
                .thenReturn(Optional.of(userWithRoles(24L, "PLAYER")));

        InternalUserLookupResponseDTO result =
                service.lookupByEmail("player@example.com");

        assertEquals(24L, result.userId());
        assertEquals(ProfileType.PLAYER, result.profileType());
    }

    @Test
    void missingEmailReturnsNotFound() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        ApplicationException exception = assertThrows(
                ApplicationException.class,
                () -> service.lookupByEmail("missing@example.com")
        );

        assertEquals(ErrorCase.NOT_FOUND, exception.getErrorCase());
    }

    @Test
    void accountWithoutChatRoleIsNotEligible() {
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(userWithRoles(31L, "ADMIN")));

        ApplicationException exception = assertThrows(
                ApplicationException.class,
                () -> service.lookupByEmail("admin@example.com")
        );

        assertEquals(ErrorCase.NOT_FOUND, exception.getErrorCase());
    }

    @Test
    void accountWithBothChatRolesIsNotEligible() {
        when(userRepository.findByEmail("ambiguous@example.com"))
                .thenReturn(Optional.of(
                        userWithRoles(32L, "FAN", "PLAYER")
                ));

        ApplicationException exception = assertThrows(
                ApplicationException.class,
                () -> service.lookupByEmail("ambiguous@example.com")
        );

        assertEquals(ErrorCase.NOT_FOUND, exception.getErrorCase());
    }

    private static User userWithRoles(Long id, String... roleNames) {
        User user = new User();
        user.setId(id);
        user.setName("Test User");
        user.setEmail("unused@example.com");

        List<UserRole> userRoles = new ArrayList<>();
        for (String roleName : roleNames) {
            Role role = new Role();
            role.setName(roleName);

            UserRole userRole = new UserRole();
            userRole.setUser(user);
            userRole.setRole(role);
            userRoles.add(userRole);
        }
        user.setUserRoles(userRoles);
        return user;
    }
}
