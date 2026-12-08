package com.uc.ms_security.config;

import com.uc.ms_security.entity.Permission;
import com.uc.ms_security.entity.Role;
import com.uc.ms_security.entity.User;
import com.uc.ms_security.repository.PermissionRepository;
import com.uc.ms_security.repository.RolePermissionRepository;
import com.uc.ms_security.repository.RoleRepository;
import com.uc.ms_security.repository.UserRepository;
import com.uc.ms_security.repository.UserRoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DatabaseSeederTests {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final PermissionRepository permissionRepository =
            mock(PermissionRepository.class);
    private final UserRoleRepository userRoleRepository =
            mock(UserRoleRepository.class);
    private final RolePermissionRepository rolePermissionRepository =
            mock(RolePermissionRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    @Test
    void explicitResetEncodesAndSavesExistingAdminPassword() throws Exception {
        User admin = new User();
        admin.setId(1L);
        admin.setEmail("admin@uc.edu.co");
        admin.setPassword("invalid-stored-password");
        Role adminRole = role(1L);
        Permission permission = new Permission();
        permission.setId(1L);

        when(userRepository.findByEmail("admin@uc.edu.co"))
                .thenReturn(Optional.of(admin));
        when(roleRepository.findByNameIgnoreCase("ADMIN"))
                .thenReturn(Optional.of(adminRole));
        when(permissionRepository.findByUrlAndMethodAndEntity(any(), any(), any()))
                .thenReturn(Optional.of(permission));
        when(userRoleRepository.existsByUserIdAndRoleId(1L, 1L))
                .thenReturn(true);
        when(rolePermissionRepository.existsByRoleIdAndPermissionId(any(), any()))
                .thenReturn(true);
        when(passwordEncoder.matches("NuevaClave123!", admin.getPassword()))
                .thenReturn(false);
        when(passwordEncoder.encode("NuevaClave123!"))
                .thenReturn("$2a$12$encoded-password-hash");
        when(userRepository.save(admin)).thenReturn(admin);

        DatabaseSeeder seeder = createSeeder("NuevaClave123!", true);
        seeder.seedDatabase().run();

        assertEquals("$2a$12$encoded-password-hash", admin.getPassword());
        verify(passwordEncoder).encode("NuevaClave123!");
        verify(userRepository).save(admin);
    }

    @Test
    void explicitResetRequiresPasswordBeforeChangingExistingAdmin() {
        User admin = new User();
        admin.setPassword("existing-hash");
        when(userRepository.findByEmail("admin@uc.edu.co"))
                .thenReturn(Optional.of(admin));
        when(roleRepository.findByNameIgnoreCase("ADMIN"))
                .thenReturn(Optional.of(role(1L)));
        DatabaseSeeder seeder = createSeeder("", true);

        assertThrows(
                IllegalStateException.class,
                () -> seeder.seedDatabase().run()
        );
        verify(userRepository, never()).save(admin);
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void grantsFanTheMatchAndLocalityReadsNeededForCheckout() throws Exception {
        User admin = new User();
        admin.setId(1L);
        Permission defaultPermission = new Permission();
        defaultPermission.setId(1L);
        Permission matches = new Permission();
        matches.setId(101L);
        Permission localities = new Permission();
        localities.setId(102L);
        Permission annotations = new Permission();
        annotations.setId(103L);
        when(userRepository.findByEmail("admin@uc.edu.co")).thenReturn(Optional.of(admin));
        when(roleRepository.findByNameIgnoreCase("ADMIN")).thenReturn(Optional.of(role(1L)));
        when(roleRepository.findByNameIgnoreCase("FAN")).thenReturn(Optional.of(role(2L)));
        when(permissionRepository.findByUrlAndMethodAndEntity(any(), any(), any()))
                .thenReturn(Optional.of(defaultPermission));
        when(permissionRepository.findByUrlAndMethodAndEntity("/api/matches", "GET", "Match"))
                .thenReturn(Optional.of(matches));
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/localities/scenario/{id}", "GET", "Locality"))
                .thenReturn(Optional.of(localities));
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/matches/{id}/annotations", "GET", "Annotation"))
                .thenReturn(Optional.of(annotations));
        when(userRoleRepository.existsByUserIdAndRoleId(1L, 1L)).thenReturn(true);
        when(rolePermissionRepository.existsByRoleIdAndPermissionId(any(), any())).thenReturn(true);

        createSeeder("", false).seedDatabase().run();

        verify(rolePermissionRepository).existsByRoleIdAndPermissionId(2L, 101L);
        verify(rolePermissionRepository).existsByRoleIdAndPermissionId(2L, 102L);
        verify(rolePermissionRepository).existsByRoleIdAndPermissionId(2L, 103L);
    }

    @Test
    void grantsFanTeamRoutesToFanAndAdminButNotPlayer() throws Exception {
        when(userRepository.findByEmail("admin@uc.edu.co"))
                .thenReturn(Optional.empty());
        when(roleRepository.findByNameIgnoreCase("ADMIN"))
                .thenReturn(Optional.of(role(1L)));
        when(permissionRepository.findByUrlAndMethodAndEntity(any(), any(), any()))
                .thenReturn(Optional.of(permission(1L)));
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/fans/me/teams", "GET", "FanTeam"
        )).thenReturn(Optional.of(permission(201L)));
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/fans/me/teams", "POST", "FanTeam"
        )).thenReturn(Optional.of(permission(202L)));
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/fans/me/teams/{id}", "DELETE", "FanTeam"
        )).thenReturn(Optional.of(permission(203L)));
        when(rolePermissionRepository.existsByRoleIdAndPermissionId(any(), any()))
                .thenReturn(true);

        createSeeder("", false).seedDatabase().run();

        for (Long permissionId : new Long[]{201L, 202L, 203L}) {
            verify(rolePermissionRepository)
                    .existsByRoleIdAndPermissionId(1L, permissionId);
            verify(rolePermissionRepository)
                    .existsByRoleIdAndPermissionId(2L, permissionId);
            verify(rolePermissionRepository, never())
                    .existsByRoleIdAndPermissionId(3L, permissionId);
        }
    }

    @Test
    void grantsTeamListReadPermissionToAdminFanAndPlayer() throws Exception {
        when(userRepository.findByEmail("admin@uc.edu.co"))
                .thenReturn(Optional.empty());
        when(roleRepository.findByNameIgnoreCase("ADMIN"))
                .thenReturn(Optional.of(role(1L)));
        when(permissionRepository.findByUrlAndMethodAndEntity(any(), any(), any()))
                .thenReturn(Optional.of(permission(1L)));
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/teams", "GET", "Team"
        )).thenReturn(Optional.of(permission(204L)));
        when(rolePermissionRepository.existsByRoleIdAndPermissionId(any(), any()))
                .thenReturn(true);

        createSeeder("", false).seedDatabase().run();

        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/teams", "GET", "Team"
        );
        verify(rolePermissionRepository)
                .existsByRoleIdAndPermissionId(1L, 204L);
        verify(rolePermissionRepository)
                .existsByRoleIdAndPermissionId(2L, 204L);
        verify(rolePermissionRepository)
                .existsByRoleIdAndPermissionId(3L, 204L);
    }

    @Test
    void grantsChatEndpointsToFanAndPlayer() throws Exception {
        Permission defaultPermission = permission(1L);
        when(userRepository.findByEmail("admin@uc.edu.co"))
                .thenReturn(Optional.empty());
        when(roleRepository.findByNameIgnoreCase("ADMIN"))
                .thenReturn(Optional.of(role(1L)));
        when(permissionRepository.findByUrlAndMethodAndEntity(any(), any(), any()))
                .thenReturn(Optional.of(defaultPermission));

        Permission createChat = permission(101L);
        Permission listChats = permission(102L);
        Permission listMessages = permission(103L);
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/chats", "POST", "Chat"
        )).thenReturn(Optional.of(createChat));
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/chats", "GET", "Chat"
        )).thenReturn(Optional.of(listChats));
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/chats/{id}/messages", "GET", "Chat"
        )).thenReturn(Optional.of(listMessages));
        when(rolePermissionRepository.existsByRoleIdAndPermissionId(any(), any()))
                .thenReturn(true);

        createSeeder("", false).seedDatabase().run();

        for (String method : new String[]{"POST", "GET"}) {
            verify(permissionRepository).findByUrlAndMethodAndEntity(
                    "/api/chats",
                    method,
                    "Chat"
            );
        }
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/chats/{id}/messages",
                "GET",
                "Chat"
        );

        for (Long permissionId : new Long[]{101L, 102L, 103L}) {
            verify(rolePermissionRepository)
                    .existsByRoleIdAndPermissionId(2L, permissionId);
            verify(rolePermissionRepository)
                    .existsByRoleIdAndPermissionId(3L, permissionId);
        }
    }

    @Test
    void seedsUserRoleAndRolePermissionEndpointsForAdmin() throws Exception {
        User admin = new User();
        admin.setId(1L);
        Role adminRole = role(1L);
        Permission permission = new Permission();
        permission.setId(1L);

        when(userRepository.findByEmail("admin@uc.edu.co"))
                .thenReturn(Optional.of(admin));
        when(roleRepository.findByNameIgnoreCase("ADMIN"))
                .thenReturn(Optional.of(adminRole));
        when(permissionRepository.findByUrlAndMethodAndEntity(any(), any(), any()))
                .thenReturn(Optional.of(permission));
        Permission fanPermission = new Permission();
        fanPermission.setId(99L);
        Permission playerCreatePermission = new Permission();
        playerCreatePermission.setId(100L);
        Permission playerReadPermission = new Permission();
        playerReadPermission.setId(101L);
        for (String method : new String[]{"POST", "GET", "PATCH"}) {
            when(permissionRepository.findByUrlAndMethodAndEntity(
                    "/api/fans/me", method, "Fan"
            )).thenReturn(Optional.of(fanPermission));
        }
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/players/me", "POST", "Player"
        )).thenReturn(Optional.of(playerCreatePermission));
        when(permissionRepository.findByUrlAndMethodAndEntity(
                "/api/players/me", "GET", "Player"
        )).thenReturn(Optional.of(playerReadPermission));
        when(userRoleRepository.existsByUserIdAndRoleId(1L, 1L))
                .thenReturn(true);
        when(rolePermissionRepository.existsByRoleIdAndPermissionId(any(), any()))
                .thenReturn(true);

        DatabaseSeeder seeder = createSeeder("", false);
        seeder.seedDatabase().run();

        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/player-teams/{id}",
                "DELETE",
                "TeamPlayer"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/roles/{id}/detail-with-permissions",
                "GET",
                "Role"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/user-roles",
                "POST",
                "UserRole"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/user-roles",
                "GET",
                "UserRole"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/user-roles/users/{id}",
                "GET",
                "UserRole"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/user-roles/roles/{id}",
                "GET",
                "UserRole"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/user-roles/{id}/{id}",
                "DELETE",
                "UserRole"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/role-permissions",
                "POST",
                "RolePermission"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/role-permissions",
                "GET",
                "RolePermission"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/role-permissions/roles/{id}",
                "GET",
                "RolePermission"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/role-permissions/permissions/{id}",
                "GET",
                "RolePermission"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/role-permissions/{id}/{id}",
                "DELETE",
                "RolePermission"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/phases",
                "POST",
                "Phase"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/phases",
                "GET",
                "Phase"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/phases/{id}",
                "GET",
                "Phase"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/phases/{id}",
                "PATCH",
                "Phase"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/phases/{id}",
                "DELETE",
                "Phase"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/phases/{id}/groups",
                "POST",
                "CompetitionGroup"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/phases/{id}/groups",
                "GET",
                "CompetitionGroup"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/groups/{id}",
                "GET",
                "CompetitionGroup"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/groups/{id}",
                "PATCH",
                "CompetitionGroup"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/groups/{id}",
                "DELETE",
                "CompetitionGroup"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/groups/{id}/teams",
                "POST",
                "CompetitionGroup"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/groups/{id}/teams",
                "GET",
                "CompetitionGroup"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/groups/{id}/teams/{id}",
                "DELETE",
                "CompetitionGroup"
        );
        verify(permissionRepository, times(2)).findByUrlAndMethodAndEntity(
                "/api/matches",
                "GET",
                "Match"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/matches/{id}",
                "GET",
                "Match"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/matches",
                "POST",
                "Match"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/matches/{id}",
                "PATCH",
                "Match"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/matches/{id}",
                "DELETE",
                "Match"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/matches/{id}/result",
                "PATCH",
                "Match"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/teams",
                "POST",
                "Team"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/teams",
                "GET",
                "Team"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/teams/{id}",
                "GET",
                "Team"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/teams/{id}",
                "PATCH",
                "Team"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/teams/{id}",
                "DELETE",
                "Team"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/sports",
                "POST",
                "Sport"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/sports",
                "GET",
                "Sport"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/sports/{id}",
                "GET",
                "Sport"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/sports/{id}",
                "PATCH",
                "Sport"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/sports/{id}",
                "DELETE",
                "Sport"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/team-sports",
                "POST",
                "TeamSport"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/team-sports",
                "GET",
                "TeamSport"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/team-sports/{id}",
                "GET",
                "TeamSport"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/team-sports/{id}",
                "PATCH",
                "TeamSport"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/team-sports/{id}",
                "DELETE",
                "TeamSport"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/registrations",
                "POST",
                "Registration"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/registrations",
                "GET",
                "Registration"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/registrations/{id}",
                "DELETE",
                "Registration"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournaments",
                "POST",
                "Tournament"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournaments",
                "GET",
                "Tournament"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournaments/{id}",
                "GET",
                "Tournament"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournaments/{id}/development",
                "GET",
                "Tournament"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournaments/{id}",
                "PATCH",
                "Tournament"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournaments/{id}",
                "DELETE",
                "Tournament"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/scenarios",
                "POST",
                "Scenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/scenarios",
                "GET",
                "Scenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/scenarios/{id}",
                "GET",
                "Scenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/scenarios/{id}",
                "PATCH",
                "Scenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/scenarios/{id}",
                "DELETE",
                "Scenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournament-scenarios",
                "POST",
                "TournamentScenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournament-scenarios",
                "GET",
                "TournamentScenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournament-scenarios/{id}",
                "GET",
                "TournamentScenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournament-scenarios/tournament/{tournamentId}",
                "GET",
                "TournamentScenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournament-scenarios/scenario/{scenarioId}",
                "GET",
                "TournamentScenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournament-scenarios/{id}/withdraw",
                "PATCH",
                "TournamentScenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/tournament-scenarios/{id}",
                "DELETE",
                "TournamentScenario"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/localities",
                "POST",
                "Locality"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/localities",
                "GET",
                "Locality"
        );
        verify(permissionRepository, times(2)).findByUrlAndMethodAndEntity(
                "/api/localities/scenario/{id}",
                "GET",
                "Locality"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/localities/{id}",
                "GET",
                "Locality"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/localities/{id}",
                "PATCH",
                "Locality"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/localities/{id}",
                "DELETE",
                "Locality"
        );
        verify(permissionRepository, times(2)).findByUrlAndMethodAndEntity(
                "/api/profile-images/{id}",
                "GET",
                "ProfileImage"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/players/me", "POST", "Player"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/players/me", "GET", "Player"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/fans/me/teams", "GET", "FanTeam"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/fans/me/teams", "POST", "FanTeam"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/fans/me/teams/{id}", "DELETE", "FanTeam"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/fans/me/payment-methods", "POST", "FanPaymentMethod"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/fans/me/payment-methods", "GET", "FanPaymentMethod"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/fans/me/payment-methods/{id}", "GET", "FanPaymentMethod"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/fans/me/payment-methods/{id}", "PATCH", "FanPaymentMethod"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/fans/me/payment-methods/{id}", "DELETE", "FanPaymentMethod"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/matches/{id}/ball", "POST", "Ball"
        );
        verify(permissionRepository, times(2)).findByUrlAndMethodAndEntity(
                "/api/matches/{id}/ball", "GET", "Ball"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/spatial-positions", "POST", "SpatialPosition"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/spatial-positions/batch", "POST", "SpatialPosition"
        );
        verify(permissionRepository, times(2)).findByUrlAndMethodAndEntity(
                "/api/matches/{id}/positions", "GET", "SpatialPosition"
        );
        verify(permissionRepository, times(2)).findByUrlAndMethodAndEntity(
                "/api/matches/{id}/positions/latest", "GET", "SpatialPosition"
        );
        verify(permissionRepository, times(2)).findByUrlAndMethodAndEntity(
                "/api/matches/{id}/tracking", "GET", "SpatialPosition"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/purchases", "GET", "Purchase"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/purchases/reservations", "POST", "Purchase"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/purchases/{id}", "GET", "Purchase"
        );
        verify(permissionRepository).findByUrlAndMethodAndEntity(
                "/api/purchases/{id}/checkout", "POST", "Purchase"
        );
        verify(rolePermissionRepository, times(149))
                .existsByRoleIdAndPermissionId(1L, 1L);
        verify(rolePermissionRepository, times(3))
                .existsByRoleIdAndPermissionId(1L, 99L);
        verify(rolePermissionRepository, times(3))
                .existsByRoleIdAndPermissionId(2L, 99L);
        verify(rolePermissionRepository, times(38))
                .existsByRoleIdAndPermissionId(2L, 1L);
        verify(rolePermissionRepository)
                .existsByRoleIdAndPermissionId(1L, 100L);
        verify(rolePermissionRepository)
                .existsByRoleIdAndPermissionId(3L, 100L);
        verify(rolePermissionRepository)
                .existsByRoleIdAndPermissionId(1L, 101L);
        verify(rolePermissionRepository)
                .existsByRoleIdAndPermissionId(3L, 101L);
        verify(rolePermissionRepository, times(6))
                .existsByRoleIdAndPermissionId(eq(3L), any());
        verify(roleRepository, never()).findByNameIgnoreCase("CONSULTOR");
        verify(roleRepository).findByNameIgnoreCase("PLAYER");
    }

    private DatabaseSeeder createSeeder(String adminPassword, boolean reset) {
        when(roleRepository.findByNameIgnoreCase("FAN"))
                .thenReturn(Optional.of(role(2L)));
        when(roleRepository.findByNameIgnoreCase("PLAYER"))
                .thenReturn(Optional.of(role(3L)));
        return new DatabaseSeeder(
                userRepository,
                roleRepository,
                permissionRepository,
                userRoleRepository,
                rolePermissionRepository,
                passwordEncoder,
                adminPassword,
                reset
        );
    }

    private static Role role(Long id) {
        Role role = new Role();
        role.setId(id);
        return role;
    }

    private static Permission permission(Long id) {
        Permission permission = new Permission();
        permission.setId(id);
        return permission;
    }
}
