package com.uc.ms_security.config;

import com.uc.ms_security.entity.Permission;
import com.uc.ms_security.entity.Role;
import com.uc.ms_security.entity.RolePermission;
import com.uc.ms_security.entity.AuthProvider;
import com.uc.ms_security.entity.User;
import com.uc.ms_security.entity.UserRole;
import com.uc.ms_security.repository.PermissionRepository;
import com.uc.ms_security.repository.RolePermissionRepository;
import com.uc.ms_security.repository.RoleRepository;
import com.uc.ms_security.repository.UserRepository;
import com.uc.ms_security.repository.UserRoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

@Configuration
public class DatabaseSeeder {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseSeeder.class);

    private static final PermissionSeed[] OWN_FAN_PERMISSIONS = {
            new PermissionSeed("POST", "/api/fans/me", "Fan"),
            new PermissionSeed("GET", "/api/fans/me", "Fan"),
            new PermissionSeed("PATCH", "/api/fans/me", "Fan"),
            new PermissionSeed("GET", "/api/fans/me/teams", "FanTeam"),
            new PermissionSeed("POST", "/api/fans/me/teams", "FanTeam"),
            new PermissionSeed("DELETE", "/api/fans/me/teams/{id}", "FanTeam"),
            new PermissionSeed(
                    "POST",
                    "/api/fans/me/payment-methods",
                    "FanPaymentMethod"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/fans/me/payment-methods",
                    "FanPaymentMethod"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/fans/me/payment-methods/{id}",
                    "FanPaymentMethod"
            ),
            new PermissionSeed(
                    "PATCH",
                    "/api/fans/me/payment-methods/{id}",
                    "FanPaymentMethod"
            ),
            new PermissionSeed(
                    "DELETE",
                    "/api/fans/me/payment-methods/{id}",
                    "FanPaymentMethod"
            ),
    };

    private static final PermissionSeed[] OWN_PLAYER_PERMISSIONS = {
            new PermissionSeed("POST", "/api/players/me", "Player"),
            new PermissionSeed("GET", "/api/players/me", "Player"),
    };

    private static final PermissionSeed[] PLAYER_PROFILE_PERMISSIONS = {
            new PermissionSeed("GET", "/api/users/{id}", "User"),
            new PermissionSeed("GET", "/api/users/{id}/profile", "Profile"),
            new PermissionSeed("POST", "/api/users/{id}/profile", "Profile"),
            new PermissionSeed("GET", "/api/profile-images/{id}", "ProfileImage"),
            new PermissionSeed("GET", "/api/matches", "Match"),
            new PermissionSeed("GET", "/api/matches/{id}/ball", "Ball"),
            new PermissionSeed("GET", "/api/matches/{id}/positions", "SpatialPosition"),
            new PermissionSeed("GET", "/api/matches/{id}/positions/latest", "SpatialPosition"),
            new PermissionSeed("GET", "/api/matches/{id}/tracking", "SpatialPosition"),
            new PermissionSeed("GET", "/api/matches/{id}/annotations", "Annotation"),
    };

    private static final PermissionSeed[] FAN_PERMISSIONS = {
            new PermissionSeed("GET", "/api/fans/me/bets", "Bet"),
            new PermissionSeed("POST", "/api/bets", "Bet"),
            new PermissionSeed("GET", "/api/matches", "Match"),
    };

    private static final PermissionSeed[] CHAT_PERMISSIONS = {
            new PermissionSeed("POST", "/api/chats", "Chat"),
            new PermissionSeed("GET", "/api/chats", "Chat"),
            new PermissionSeed("GET", "/api/chats/{id}/messages", "Chat"),
    };

    private static final PermissionSeed[] TEAM_READ_PERMISSIONS = {
            new PermissionSeed("GET", "/api/teams", "Team"),
    };

    private static final PermissionSeed[] PURCHASE_PERMISSIONS = {
            new PermissionSeed("GET", "/api/purchases", "Purchase"),
            new PermissionSeed("POST", "/api/purchases/reservations", "Purchase"),
            new PermissionSeed("GET", "/api/purchases/{id}", "Purchase"),
            new PermissionSeed("POST", "/api/purchases/{id}/checkout", "Purchase"),
    };

    private static final PermissionSeed[] ADMIN_PERMISSIONS = {
            new PermissionSeed("GET", "/api/users", "User"),
            new PermissionSeed("POST", "/api/users", "User"),
            new PermissionSeed("GET", "/api/users/{id}", "User"),
            new PermissionSeed("PUT", "/api/users/{id}", "User"),
            new PermissionSeed("DELETE", "/api/users/{id}", "User"),
            new PermissionSeed("GET", "/api/users/{id}/profile", "Profile"),
            new PermissionSeed("POST", "/api/users/{id}/profile", "Profile"),
            new PermissionSeed("PUT", "/api/users/{id}/profile", "Profile"),
            new PermissionSeed("DELETE", "/api/users/{id}/profile", "Profile"),
            new PermissionSeed("GET", "/api/profile-images/{id}", "ProfileImage"),
            new PermissionSeed("GET", "/api/roles", "Role"),
            new PermissionSeed("POST", "/api/roles", "Role"),
            new PermissionSeed("GET", "/api/roles/{id}", "Role"),
            new PermissionSeed(
                    "GET",
                    "/api/roles/{id}/detail-with-permissions",
                    "Role"
            ),
            new PermissionSeed("PUT", "/api/roles/{id}", "Role"),
            new PermissionSeed("DELETE", "/api/roles/{id}", "Role"),
            new PermissionSeed("GET", "/api/permissions", "Permission"),
            new PermissionSeed("POST", "/api/permissions", "Permission"),
            new PermissionSeed("GET", "/api/permissions/{id}", "Permission"),
            new PermissionSeed("PUT", "/api/permissions/{id}", "Permission"),
            new PermissionSeed("DELETE", "/api/permissions/{id}", "Permission"),
            new PermissionSeed("POST", "/api/user-roles", "UserRole"),
            new PermissionSeed("GET", "/api/user-roles", "UserRole"),
            new PermissionSeed("GET", "/api/user-roles/users/{id}", "UserRole"),
            new PermissionSeed("GET", "/api/user-roles/roles/{id}", "UserRole"),
            new PermissionSeed(
                    "DELETE",
                    "/api/user-roles/{id}/{id}",
                    "UserRole"
            ),
            new PermissionSeed("POST", "/api/role-permissions", "RolePermission"),
            new PermissionSeed("GET", "/api/role-permissions", "RolePermission"),
            new PermissionSeed(
                    "GET",
                    "/api/role-permissions/roles/{id}",
                    "RolePermission"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/role-permissions/permissions/{id}",
                    "RolePermission"
            ),
            new PermissionSeed(
                    "DELETE",
                    "/api/role-permissions/{id}/{id}",
                    "RolePermission"
            ),
            new PermissionSeed("POST", "/api/phases", "Phase"),
            new PermissionSeed("GET", "/api/phases", "Phase"),
            new PermissionSeed("GET", "/api/phases/{id}", "Phase"),
            new PermissionSeed("PATCH", "/api/phases/{id}", "Phase"),
            new PermissionSeed("DELETE", "/api/phases/{id}", "Phase"),
            new PermissionSeed(
                    "POST",
                    "/api/phases/{id}/groups",
                    "CompetitionGroup"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/phases/{id}/groups",
                    "CompetitionGroup"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/groups/{id}",
                    "CompetitionGroup"
            ),
            new PermissionSeed(
                    "PATCH",
                    "/api/groups/{id}",
                    "CompetitionGroup"
            ),
            new PermissionSeed(
                    "DELETE",
                    "/api/groups/{id}",
                    "CompetitionGroup"
            ),
            new PermissionSeed(
                    "POST",
                    "/api/groups/{id}/teams",
                    "CompetitionGroup"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/groups/{id}/teams",
                    "CompetitionGroup"
            ),
            new PermissionSeed(
                    "DELETE",
                    "/api/groups/{id}/teams/{id}",
                    "CompetitionGroup"
            ),
            new PermissionSeed("GET", "/api/matches", "Match"),
            new PermissionSeed("GET", "/api/matches/{id}", "Match"),
            new PermissionSeed("POST", "/api/matches", "Match"),
            new PermissionSeed("PATCH", "/api/matches/{id}", "Match"),
            new PermissionSeed("PATCH", "/api/matches/{id}/result", "Match"),
            new PermissionSeed("POST", "/api/matches/{id}/ball", "Ball"),
            new PermissionSeed("GET", "/api/matches/{id}/ball", "Ball"),
            new PermissionSeed("POST", "/api/spatial-positions", "SpatialPosition"),
            new PermissionSeed("POST", "/api/spatial-positions/batch", "SpatialPosition"),
            new PermissionSeed("GET", "/api/matches/{id}/positions", "SpatialPosition"),
            new PermissionSeed("GET", "/api/matches/{id}/positions/latest", "SpatialPosition"),
            new PermissionSeed("GET", "/api/matches/{id}/tracking", "SpatialPosition"),
            new PermissionSeed("POST", "/api/teams", "Team"),
            new PermissionSeed("GET", "/api/teams/{id}", "Team"),
            new PermissionSeed("PATCH", "/api/teams/{id}", "Team"),
            new PermissionSeed("DELETE", "/api/teams/{id}", "Team"),
            new PermissionSeed("POST", "/api/sports", "Sport"),
            new PermissionSeed("GET", "/api/sports", "Sport"),
            new PermissionSeed("GET", "/api/sports/{id}", "Sport"),
            new PermissionSeed("PATCH", "/api/sports/{id}", "Sport"),
            new PermissionSeed("DELETE", "/api/sports/{id}", "Sport"),
            new PermissionSeed("POST", "/api/team-sports", "TeamSport"),
            new PermissionSeed("GET", "/api/team-sports", "TeamSport"),
            new PermissionSeed("GET", "/api/team-sports/{id}", "TeamSport"),
            new PermissionSeed("PATCH", "/api/team-sports/{id}", "TeamSport"),
            new PermissionSeed("DELETE", "/api/team-sports/{id}", "TeamSport"),
            new PermissionSeed("POST", "/api/registrations", "Registration"),
            new PermissionSeed("GET", "/api/registrations", "Registration"),
            new PermissionSeed("DELETE", "/api/registrations/{id}", "Registration"),
            new PermissionSeed("POST", "/api/scenarios", "Scenario"),
            new PermissionSeed("GET", "/api/scenarios", "Scenario"),
            new PermissionSeed("GET", "/api/scenarios/{id}", "Scenario"),
            new PermissionSeed("PATCH", "/api/scenarios/{id}", "Scenario"),
            new PermissionSeed("DELETE", "/api/scenarios/{id}", "Scenario"),
            new PermissionSeed("POST", "/api/tournaments", "Tournament"),
            new PermissionSeed("GET", "/api/tournaments", "Tournament"),
            new PermissionSeed("GET", "/api/tournaments/{id}", "Tournament"),
            new PermissionSeed(
                    "GET",
                    "/api/tournaments/{id}/development",
                    "Tournament"
            ),
            new PermissionSeed("PATCH", "/api/tournaments/{id}", "Tournament"),
            new PermissionSeed("DELETE", "/api/tournaments/{id}", "Tournament"),
            new PermissionSeed(
                    "POST",
                    "/api/tournament-scenarios",
                    "TournamentScenario"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/tournament-scenarios",
                    "TournamentScenario"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/tournament-scenarios/{id}",
                    "TournamentScenario"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/tournament-scenarios/tournament/{tournamentId}",
                    "TournamentScenario"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/tournament-scenarios/scenario/{scenarioId}",
                    "TournamentScenario"
            ),
            new PermissionSeed(
                    "PATCH",
                    "/api/tournament-scenarios/{id}/withdraw",
                    "TournamentScenario"
            ),
            new PermissionSeed(
                    "DELETE",
                    "/api/tournament-scenarios/{id}",
                    "TournamentScenario"
            ),
            new PermissionSeed("POST", "/api/localities", "Locality"),
            new PermissionSeed("GET", "/api/localities", "Locality"),
            new PermissionSeed(
                    "GET",
                    "/api/localities/scenario/{id}",
                    "Locality"
            ),
            new PermissionSeed("GET", "/api/localities/{id}", "Locality"),
            new PermissionSeed("PATCH", "/api/localities/{id}", "Locality"),
            new PermissionSeed("DELETE", "/api/localities/{id}", "Locality"),
            new PermissionSeed("POST", "/api/payment-methods", "PaymentMethod"),
            new PermissionSeed("GET", "/api/payment-methods", "PaymentMethod"),
            new PermissionSeed("GET", "/api/payment-methods/{id}", "PaymentMethod"),
            new PermissionSeed("PATCH", "/api/payment-methods/{id}", "PaymentMethod"),
            new PermissionSeed("DELETE", "/api/payment-methods/{id}", "PaymentMethod"),
            new PermissionSeed("POST", "/api/bets", "Bet"),
            new PermissionSeed("GET", "/api/fans/me/bets", "Bet"),
            new PermissionSeed("GET", "/api/matches/{id}/bets", "Bet"),
            new PermissionSeed("PATCH", "/api/matches/{id}/bets/settle", "Bet"),
            new PermissionSeed("GET", "/api/bets", "Bet"),
            new PermissionSeed("GET", "/api/bets/{id}", "Bet"),
            new PermissionSeed("PATCH", "/api/bets/{id}/settle", "Bet"),
            new PermissionSeed("PATCH", "/api/bets/{id}/cancel", "Bet"),
            new PermissionSeed("DELETE", "/api/matches/{id}", "Match"),
            new PermissionSeed("POST", "/api/players", "Player"),
            new PermissionSeed("GET", "/api/players", "Player"),
            new PermissionSeed("GET", "/api/players/{id}", "Player"),
            new PermissionSeed("GET", "/api/players/{id}/profile", "Player"),
            new PermissionSeed("PATCH", "/api/players/{id}", "Player"),
            new PermissionSeed("DELETE", "/api/players/{id}", "Player"),
            new PermissionSeed("POST", "/api/skills", "Skill"),
            new PermissionSeed("GET", "/api/skills", "Skill"),
            new PermissionSeed("GET", "/api/skills/{id}", "Skill"),
            new PermissionSeed("PATCH", "/api/skills/{id}", "Skill"),
            new PermissionSeed("DELETE", "/api/skills/{id}", "Skill"),
            new PermissionSeed(
                    "POST",
                    "/api/players/{id}/skills",
                    "PlayerSkill"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/players/{id}/skills",
                    "PlayerSkill"
            ),
            new PermissionSeed(
                    "PATCH",
                    "/api/players/{id}/skills/{id}",
                    "PlayerSkill"
            ),
            new PermissionSeed(
                    "DELETE",
                    "/api/players/{id}/skills/{id}",
                    "PlayerSkill"
            ),
            new PermissionSeed("GET", "/api/skills/{id}/players", "PlayerSkill"),
            new PermissionSeed("POST", "/api/teams/{id}/players", "TeamPlayer"),
            new PermissionSeed(
                    "PATCH",
                    "/api/teams/{id}/players/{id}/retirement",
                    "TeamPlayer"
            ),
            new PermissionSeed("GET", "/api/teams/{id}/players", "TeamPlayer"),
            new PermissionSeed("GET", "/api/players/{id}/teams", "TeamPlayer"),
            new PermissionSeed("DELETE", "/api/player-teams/{id}", "TeamPlayer"),
            new PermissionSeed(
                    "POST",
                    "/api/matches/{id}/annotations",
                    "Annotation"
            ),
            new PermissionSeed(
                    "GET",
                    "/api/matches/{id}/annotations",
                    "Annotation"
            ),
            new PermissionSeed("PATCH", "/api/annotations/{id}", "Annotation"),
            new PermissionSeed("DELETE", "/api/annotations/{id}", "Annotation"),
    };

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;
    private final boolean resetAdminPassword;

    public DatabaseSeeder(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            UserRoleRepository userRoleRepository,
            RolePermissionRepository rolePermissionRepository,
            PasswordEncoder passwordEncoder,
            @Value("${SEED_ADMIN_PASSWORD:}") String adminPassword,
            @Value("${RESET_ADMIN_PASSWORD:false}") boolean resetAdminPassword) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRoleRepository = userRoleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.resetAdminPassword = resetAdminPassword;
    }

    @Bean
    CommandLineRunner seedDatabase() {
        return arguments -> {
            Role adminRole = findOrCreateRole("ADMIN", "Administrador");
            Role fanRole = findOrCreateRole("FAN", "Aficionado");
            Role playerRole = findOrCreateRole("PLAYER", "Jugador");

            User adminUser = findOrCreateAdminUser();
            if (adminUser != null) {
                assignRole(adminUser, adminRole);
            }

            for (PermissionSeed seed : ADMIN_PERMISSIONS) {
                assignPermission(adminRole, findOrCreatePermission(seed));
            }

            for (PermissionSeed seed : OWN_FAN_PERMISSIONS) {
                Permission permission = findOrCreatePermission(seed);
                assignPermission(adminRole, permission);
                assignPermission(fanRole, permission);
            }

            for (PermissionSeed seed : OWN_PLAYER_PERMISSIONS) {
                Permission permission = findOrCreatePermission(seed);
                assignPermission(adminRole, permission);
                assignPermission(playerRole, permission);
            }

            // Permite crear el segundo perfil (fan <-> jugador) desde /my-profile.
            for (PermissionSeed seed : OWN_PLAYER_PERMISSIONS) {
                assignPermission(fanRole, findOrCreatePermission(seed));
            }
            for (PermissionSeed seed : OWN_FAN_PERMISSIONS) {
                if ("/api/fans/me".equals(seed.url())
                        && !"PATCH".equals(seed.method())) {
                    assignPermission(playerRole, findOrCreatePermission(seed));
                }
            }

            for (PermissionSeed seed : FAN_PERMISSIONS) {
                Permission permission = findOrCreatePermission(seed);
                assignPermission(fanRole, permission);
                assignPermission(playerRole, permission);
            }

            // Un jugador también puede apostar: mismos permisos de apuesta,
            // pagos y compras que el aficionado.
            for (PermissionSeed seed : OWN_FAN_PERMISSIONS) {
                if ("FanPaymentMethod".equals(seed.entity())) {
                    assignPermission(playerRole, findOrCreatePermission(seed));
                }
            }
            for (PermissionSeed seed : PURCHASE_PERMISSIONS) {
                assignPermission(playerRole, findOrCreatePermission(seed));
            }
            // Equipos propios del jugador.
            assignPermission(
                    playerRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/players/{id}/teams", "TeamPlayer")
                    )
            );

            for (PermissionSeed seed : CHAT_PERMISSIONS) {
                Permission permission = findOrCreatePermission(seed);
                assignPermission(adminRole, permission);
                assignPermission(fanRole, permission);
                assignPermission(playerRole, permission);
                roleRepository.findByNameIgnoreCase("CONSULTOR")
                        .ifPresent(legacyRole -> assignPermission(legacyRole, permission));
            }

            for (PermissionSeed seed : TEAM_READ_PERMISSIONS) {
                Permission permission = findOrCreatePermission(seed);
                assignPermission(adminRole, permission);
                assignPermission(fanRole, permission);
                assignPermission(playerRole, permission);
            }

            for (PermissionSeed seed : PURCHASE_PERMISSIONS) {
                Permission permission = findOrCreatePermission(seed);
                assignPermission(adminRole, permission);
                assignPermission(fanRole, permission);
            }

            assignPermission(fanRole,
                    findOrCreatePermission(new PermissionSeed("GET", "/api/localities/scenario/{id}", "Locality")));

            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/users", "User")
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/users/{id}", "User")
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed(
                                    "GET",
                                    "/api/users/{id}/profile",
                                    "Profile"
                            )
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed(
                                    "POST",
                                    "/api/users/{id}/profile",
                                    "Profile"
                            )
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed(
                                    "GET",
                                    "/api/profile-images/{id}",
                                    "ProfileImage"
                            )
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/players", "Player")
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/players/{id}", "Player")
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed(
                                    "GET",
                                    "/api/players/{id}/profile",
                                    "Player"
                            )
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/skills", "Skill")
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/skills/{id}", "Skill")
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed(
                                    "GET",
                                    "/api/players/{id}/skills",
                                    "PlayerSkill"
                            )
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed(
                                    "GET",
                                    "/api/skills/{id}/players",
                                    "PlayerSkill"
                            )
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed(
                                    "GET",
                                    "/api/teams/{id}/players",
                                    "TeamPlayer"
                            )
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed(
                                    "GET",
                                    "/api/players/{id}/teams",
                                    "TeamPlayer"
                            )
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/matches/{id}/ball", "Ball")
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/matches/{id}/positions", "SpatialPosition")
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/matches/{id}/positions/latest", "SpatialPosition")
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed("GET", "/api/matches/{id}/tracking", "SpatialPosition")
                    )
            );
            assignPermission(
                    fanRole,
                    findOrCreatePermission(
                            new PermissionSeed(
                                    "GET",
                                    "/api/matches/{id}/annotations",
                                    "Annotation"
                            )
                    )
            );

            for (PermissionSeed seed : PLAYER_PROFILE_PERMISSIONS) {
                assignPermission(playerRole, findOrCreatePermission(seed));
            }
        };
    }

    private Role findOrCreateRole(String name, String description) {
        return roleRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setName(name);
                    role.setDescription(description);
                    return roleRepository.save(role);
                });
    }

    private User findOrCreateAdminUser() {
        Optional<User> existingUser = userRepository.findByEmail("admin@uc.edu.co");

        if (existingUser.isPresent()) {
            User user = existingUser.get();
            if (!resetAdminPassword) {
                return user;
            }
            if (adminPassword == null || adminPassword.isBlank()) {
                throw new IllegalStateException(
                        "SEED_ADMIN_PASSWORD es obligatorio cuando "
                                + "RESET_ADMIN_PASSWORD=true"
                );
            }
            if (passwordEncoder.matches(adminPassword, user.getPassword())) {
                logger.info(
                        "La contraseña de admin@uc.edu.co ya está restablecida"
                );
                return user;
            }

            user.setPassword(passwordEncoder.encode(adminPassword));
            user.setAuthProvider(AuthProvider.LOCAL_PASSWORD);
            User savedUser = userRepository.save(user);
            logger.info("Se restableció la contraseña de admin@uc.edu.co");
            return savedUser;
        }

        if (adminPassword == null || adminPassword.isBlank()) {
            logger.warn(
                    "No se creó admin@uc.edu.co: configura "
                            + "SEED_ADMIN_PASSWORD para habilitar el usuario semilla"
            );
            return null;
        }

        User user = new User();
        user.setName("Administrador");
        user.setEmail("admin@uc.edu.co");
        user.setPassword(passwordEncoder.encode(adminPassword));
        user.setAuthProvider(AuthProvider.LOCAL_PASSWORD);
        return userRepository.save(user);
    }

    private Permission findOrCreatePermission(PermissionSeed seed) {
        return permissionRepository.findByUrlAndMethodAndEntity(
                        seed.url(),
                        seed.method(),
                        seed.entity()
                )
                .orElseGet(() -> {
                    Permission permission = new Permission();
                    permission.setUrl(seed.url());
                    permission.setMethod(seed.method());
                    permission.setEntity(seed.entity());
                    return permissionRepository.save(permission);
                });
    }

    private void assignRole(User user, Role role) {
        if (!userRoleRepository.existsByUserIdAndRoleId(user.getId(), role.getId())) {
            UserRole userRole = new UserRole();
            userRole.setUser(user);
            userRole.setRole(role);
            userRoleRepository.save(userRole);
        }
    }

    private void assignPermission(Role role, Permission permission) {
        if (!rolePermissionRepository.existsByRoleIdAndPermissionId(
                role.getId(),
                permission.getId())) {
            RolePermission rolePermission = new RolePermission();
            rolePermission.setRole(role);
            rolePermission.setPermission(permission);
            rolePermissionRepository.save(rolePermission);
        }
    }

    private record PermissionSeed(String method, String url, String entity) {
    }
}