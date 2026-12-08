package com.iiitb.erp.salary.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private Google google = new Google();
    private Seed seed = new Seed();

    @Getter
    @Setter
    public static class Cors {
        private String allowedOrigins = "http://localhost:5173";
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long expirationMs = 3600000L;
    }

    @Getter
    @Setter
    public static class Google {
        private String clientId = "";
        private String clientSecret = "";
        private String redirectUri = "http://localhost:5173/auth/callback";
        private String jwkSetUri = "https://www.googleapis.com/oauth2/v3/certs";
        private String tokenUri = "https://oauth2.googleapis.com/token";
    }

    @Getter
    @Setter
    public static class Seed {
        private boolean enabled = true;
        private String adminEmail = "accounts.admin@iiitb.ac.in";
        private String userEmail = "faculty.user@iiitb.ac.in";
    }
}
