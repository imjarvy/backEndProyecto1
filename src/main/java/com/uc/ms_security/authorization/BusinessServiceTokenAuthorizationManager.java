package com.uc.ms_security.authorization;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.function.Supplier;

@Component
public class BusinessServiceTokenAuthorizationManager
        implements AuthorizationManager<RequestAuthorizationContext> {

    private static final String SERVICE_TOKEN_HEADER = "X-Service-Token";

    private final String expectedToken;

    public BusinessServiceTokenAuthorizationManager(
            @Value("${security.internal.business-service-token:}")
            String expectedToken) {
        this.expectedToken = expectedToken;
    }

    @Override
    public AuthorizationResult authorize(
            Supplier<? extends Authentication> authenticationSupplier,
            RequestAuthorizationContext context) {
        HttpServletRequest request = context.getRequest();
        String providedToken = request.getHeader(SERVICE_TOKEN_HEADER);

        boolean authorized = StringUtils.hasText(expectedToken)
                && StringUtils.hasText(providedToken)
                && MessageDigest.isEqual(
                        expectedToken.getBytes(StandardCharsets.UTF_8),
                        providedToken.getBytes(StandardCharsets.UTF_8)
                );

        return new AuthorizationDecision(authorized);
    }
}
