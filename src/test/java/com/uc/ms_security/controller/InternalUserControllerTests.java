package com.uc.ms_security.controller;

import com.uc.ms_security.authorization.BusinessServiceTokenAuthorizationManager;
import com.uc.ms_security.authorization.CookieBearerTokenResolver;
import com.uc.ms_security.authorization.DynamicAuthorizationManager;
import com.uc.ms_security.config.SecurityConfig;
import com.uc.ms_security.dto.user.InternalUserLookupResponseDTO;
import com.uc.ms_security.dto.user.InternalChatUserResponseDTO;
import com.uc.ms_security.dto.user.ProfileType;
import com.uc.ms_security.exception.ApplicationException;
import com.uc.ms_security.exception.ErrorCase;
import com.uc.ms_security.service.InternalUserLookupService;
import com.uc.ms_security.service.PermissionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InternalUserController.class)
@Import({
        SecurityConfig.class,
        DynamicAuthorizationManager.class,
        CookieBearerTokenResolver.class,
        BusinessServiceTokenAuthorizationManager.class
})
@ImportAutoConfiguration({
        SecurityAutoConfiguration.class,
        ServletWebSecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class
})
@TestPropertySource(properties =
        "security.internal.business-service-token=test-business-service-token")
class InternalUserControllerTests {

    private static final String SERVICE_TOKEN = "test-business-service-token";
    private static final String ENDPOINT = "/api/internal/users/lookup-by-email";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InternalUserLookupService internalUserLookupService;

    @MockitoBean
    private PermissionService permissionService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void validServiceTokenReturnsOnlyLookupFields() throws Exception {
        when(internalUserLookupService.lookupByEmail("PERSON@EXAMPLE.COM"))
                .thenReturn(new InternalUserLookupResponseDTO(
                        123L,
                        ProfileType.FAN,
                        "Person"
                ));

        mockMvc.perform(post(ENDPOINT)
                        .header("X-Service-Token", SERVICE_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":" PERSON@EXAMPLE.COM "}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().json(
                        "{\"userId\":123,\"profileType\":\"FAN\",\"name\":\"Person\"}",
                        JsonCompareMode.STRICT
                ));

        verify(internalUserLookupService)
                .lookupByEmail("PERSON@EXAMPLE.COM");
    }

    @Test
    void validServiceTokenReturnsNamesOnlyForChatUsers() throws Exception {
        when(internalUserLookupService.lookupChatUsersByIds(
                java.util.List.of(123L, 456L)
        )).thenReturn(java.util.List.of(
                new InternalChatUserResponseDTO(123L, "Person")
        ));

        mockMvc.perform(post("/api/internal/users/lookup-by-ids")
                        .header("X-Service-Token", SERVICE_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userIds":[123,456]}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().json(
                        "[{\"userId\":123,\"name\":\"Person\"}]",
                        JsonCompareMode.STRICT
                ));
    }

    @Test
    void lookupByIdsRequiresServiceToken() throws Exception {
        mockMvc.perform(post("/api/internal/users/lookup-by-ids")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userIds":[123]}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(internalUserLookupService, permissionService);
    }

    @Test
    void nonexistentEligibleRecipientReturnsNotFound() throws Exception {
        when(internalUserLookupService.lookupByEmail("missing@example.com"))
                .thenThrow(new ApplicationException(
                        ErrorCase.NOT_FOUND,
                        "Destinatario de chat no encontrado"
                ));

        mockMvc.perform(post(ENDPOINT)
                        .header("X-Service-Token", SERVICE_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"missing@example.com"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidEmailReturnsBadRequest() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header("X-Service-Token", SERVICE_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(internalUserLookupService);
    }

    @Test
    void blankEmailReturnsBadRequest() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header("X-Service-Token", SERVICE_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"   "}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(internalUserLookupService);
    }

    @Test
    void missingServiceTokenIsUnauthorized() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"person@example.com"}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(internalUserLookupService, permissionService);
    }

    @Test
    void incorrectServiceTokenIsUnauthorized() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header("X-Service-Token", "incorrect-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"person@example.com"}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(internalUserLookupService, permissionService);
    }

    @Test
    void authenticatedUserWithoutServiceTokenIsForbidden() throws Exception {
        when(jwtDecoder.decode("regular-user-token"))
                .thenReturn(Jwt.withTokenValue("regular-user-token")
                        .header("alg", "none")
                        .subject("17")
                        .build());

        mockMvc.perform(post(ENDPOINT)
                        .header("Authorization", "Bearer regular-user-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"person@example.com"}
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(internalUserLookupService, permissionService);
    }
}
