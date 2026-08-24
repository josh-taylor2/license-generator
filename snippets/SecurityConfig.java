/**
 * PORTFOLIO SNIPPET: Spring Security + OAuth2/OIDC configuration
 *
 * Demonstrates:
 * - OAuth2 login with OIDC provider (Okta/Keycloak)
 * - JWT resource server configuration
 * - Custom security filter chain with endpoint-level authorization
 * - Externalized configuration via @Value injection
 * - CSRF protection with API exclusions
 * - Swagger/OpenAPI endpoints excluded from auth
 */

@Configuration
public class SecurityConfig {

    @Value("${security.config.oidc.issuer-uri}")
    private String issuerUri;

    @Value("${security.config.oidc.client-id}")
    private String clientId;

    @Value("${security.config.oidc.client-secret}")
    private String clientSecret;

    @Value("${security.config.oidc.jwk-set-uri}")
    private String jwkSetUri;

    @Value("${security.config.oidc.redirect-uri}")
    private String redirectUri;

    @Value("${security.config.oidc.authorization-uri}")
    private String authorizationUri;

    @Value("${security.config.oidc.token-uri}")
    private String tokenUri;

    @Bean
    @Primary
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/health").permitAll()
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().authenticated())
            .oauth2Login(oauth2 -> oauth2
                .clientRegistrationRepository(clientRegistrationRepository()))
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.decoder(jwtDecoder())))
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/**"));
        return http.build();
    }

    @Bean
    public ClientRegistrationRepository clientRegistrationRepository() {
        return new InMemoryClientRegistrationRepository(oidcClientRegistration());
    }

    private ClientRegistration oidcClientRegistration() {
        return ClientRegistration.withRegistrationId("oidc-provider")
            .clientId(clientId)
            .clientSecret(clientSecret)
            .issuerUri(issuerUri)
            .authorizationUri(authorizationUri)
            .tokenUri(tokenUri)
            .jwkSetUri(jwkSetUri)
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri(redirectUri)
            .scope("openid", "profile", "email")
            .build();
    }
}
