package com.iiitb.erp.salary.security;

import com.iiitb.erp.salary.config.AppProperties;
import com.iiitb.erp.salary.dto.GoogleAuthRequest;
import com.iiitb.erp.salary.exception.InvalidOAuthTokenException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * Verifies Google OAuth 2.0 credentials using either:
 * 1) Authorization Code flow (exchanges code + client_secret at Google's token endpoint, then verifies id_token), or
 * 2) Google Identity Services ID Token flow (cryptographically verifies id_token against Google's JWKS).
 */
@Slf4j
@Service
public class GoogleTokenVerifierServiceImpl implements GoogleTokenVerifierService {

    private static final List<String> VALID_ISSUERS = List.of("https://accounts.google.com", "accounts.google.com");

    private final AppProperties appProperties;
    private final RestTemplate restTemplate;
    private volatile JwtDecoder googleJwtDecoder;

    public GoogleTokenVerifierServiceImpl(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.restTemplate = new RestTemplate();
    }

    @Override
    public GoogleUserInfo verify(GoogleAuthRequest request) {
        if (request == null) {
            throw new InvalidOAuthTokenException("Authentication request payload is required.");
        }

        String clientId = appProperties.getGoogle().getClientId();
        if (clientId == null || clientId.isBlank()) {
            throw new InvalidOAuthTokenException(
                    "Google OAuth is not configured on the backend. Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET."
            );
        }

        String idToken = request.getIdToken();
        if ((idToken == null || idToken.isBlank()) && request.getCode() != null && !request.getCode().isBlank()) {
            idToken = exchangeAuthorizationCodeForIdToken(request.getCode().trim(), request.getRedirectUri(), clientId);
        }

        if (idToken == null || idToken.isBlank()) {
            throw new InvalidOAuthTokenException("Either Google authorization code or idToken must be provided.");
        }

        return decodeAndValidateGoogleIdToken(idToken.trim(), clientId);
    }

    private String exchangeAuthorizationCodeForIdToken(String code, String requestRedirectUri, String clientId) {
        String clientSecret = appProperties.getGoogle().getClientSecret();
        if (clientSecret == null || clientSecret.isBlank()) {
            throw new InvalidOAuthTokenException(
                    "GOOGLE_CLIENT_SECRET is required on the backend for OAuth Authorization Code exchange."
            );
        }

        String redirectUri = (requestRedirectUri != null && !requestRedirectUri.isBlank())
                ? requestRedirectUri.trim()
                : appProperties.getGoogle().getRedirectUri();

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("code", code);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("redirect_uri", redirectUri);
        form.add("grant_type", "authorization_code");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(form, headers);

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    appProperties.getGoogle().getTokenUri(),
                    HttpMethod.POST,
                    entity,
                    new ParameterizedTypeReference<>() {}
            );
            Map<String, Object> body = response.getBody();
            if (body == null || body.get("id_token") == null) {
                throw new InvalidOAuthTokenException("Google token response did not include an id_token.");
            }
            return body.get("id_token").toString();
        } catch (RestClientException ex) {
            log.warn("Failed to exchange Google OAuth authorization code: {}", ex.getMessage());
            throw new InvalidOAuthTokenException("Failed to verify Google OAuth authorization code. It may be expired or invalid.");
        }
    }

    private GoogleUserInfo decodeAndValidateGoogleIdToken(String idToken, String expectedClientId) {
        Jwt jwt;
        try {
            jwt = getJwtDecoder().decode(idToken);
        } catch (JwtException ex) {
            log.warn("Invalid Google ID token: {}", ex.getMessage());
            throw new InvalidOAuthTokenException("Invalid or expired Google ID token.");
        }

        String issuer = jwt.getIssuer() != null ? jwt.getIssuer().toString() : null;
        if (issuer == null || !VALID_ISSUERS.contains(issuer)) {
            throw new InvalidOAuthTokenException("Untrusted Google token issuer.");
        }

        List<String> audiences = jwt.getAudience();
        if (audiences == null || !audiences.contains(expectedClientId)) {
            throw new InvalidOAuthTokenException("Google token audience does not match configured client ID.");
        }

        Boolean emailVerified = jwt.getClaimAsBoolean("email_verified");
        if (!Boolean.TRUE.equals(emailVerified)) {
            throw new InvalidOAuthTokenException("Google account email address is not verified.");
        }

        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank()) {
            throw new InvalidOAuthTokenException("Google ID token does not contain an email claim.");
        }

        String name = jwt.getClaimAsString("name");
        String picture = jwt.getClaimAsString("picture");
        return new GoogleUserInfo(email.trim().toLowerCase(), name, picture);
    }

    private JwtDecoder getJwtDecoder() {
        if (googleJwtDecoder == null) {
            synchronized (this) {
                if (googleJwtDecoder == null) {
                    googleJwtDecoder = NimbusJwtDecoder.withJwkSetUri(appProperties.getGoogle().getJwkSetUri()).build();
                }
            }
        }
        return googleJwtDecoder;
    }
}
