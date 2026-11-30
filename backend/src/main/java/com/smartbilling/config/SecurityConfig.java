package com.smartbilling.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.smartbilling.dto.ApiErrorResponse;
import com.smartbilling.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

@Configuration
public class SecurityConfig {

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        public UserDetailsService userDetailsService(UserRepository repository) {
                return email -> {
                        var user = repository.findByEmail(email)
                                        .orElseThrow(() -> new UsernameNotFoundException("User not found"));

                        return org.springframework.security.core.userdetails.User
                                        .withUsername(user.getEmail())
                                        .password(user.getPassword())
                                        .roles(user.getRole().name())
                                        .build();
                };
        }

        @Bean
        public AuthenticationManager authenticationManager(
                        UserDetailsService userDetailsService,
                        PasswordEncoder passwordEncoder) {
                DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);

                provider.setPasswordEncoder(passwordEncoder);

                return new ProviderManager(provider);
        }

        @Bean
        public SecretKey jwtSecretKey(
                        @Value("${app.jwt.secret}") String encodedSecret) {
                byte[] secretBytes = Base64.getDecoder().decode(encodedSecret);

                if (secretBytes.length < 32) {
                        throw new IllegalArgumentException(
                                        "JWT_SECRET must contain at least 32 random bytes encoded as Base64");
                }

                return new SecretKeySpec(secretBytes, "HmacSHA256");
        }

        @Bean
        public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
                return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
        }

        @Bean
        public JwtDecoder jwtDecoder(
                        SecretKey jwtSecretKey,
                        @Value("${app.jwt.issuer}") String issuer) {
                NimbusJwtDecoder decoder = NimbusJwtDecoder
                                .withSecretKey(jwtSecretKey)
                                .macAlgorithm(MacAlgorithm.HS256)
                                .build();

                decoder.setJwtValidator(
                                JwtValidators.createDefaultWithIssuer(issuer));

                return decoder;
        }

        @Bean
        public JwtAuthenticationConverter jwtAuthenticationConverter() {
                JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();

                authoritiesConverter.setAuthoritiesClaimName("roles");
                authoritiesConverter.setAuthorityPrefix("ROLE_");

                JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

                converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);

                return converter;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http,
                        JwtAuthenticationConverter jwtAuthenticationConverter,
                        ObjectMapper objectMapper) throws Exception {

                http
                                .cors(Customizer.withDefaults())
                                // Authentication uses bearer headers, not browser session cookies.
                                .csrf(AbstractHttpConfigurer::disable)
                                .formLogin(AbstractHttpConfigurer::disable)
                                .httpBasic(AbstractHttpConfigurer::disable)
                                .logout(AbstractHttpConfigurer::disable)
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                                .requestMatchers(
                                                                "/swagger-ui.html",
                                                                "/swagger-ui/**",
                                                                "/v3/api-docs",
                                                                "/v3/api-docs/**")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/health")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.POST, "/api/auth/login")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.POST, "/api/auth/register")
                                                .hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.GET, "/api/auth/me")
                                                .hasAnyRole("ADMIN", "CASHIER")
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/products",
                                                                "/api/products/**")
                                                .hasAnyRole("ADMIN", "CASHIER")
                                                .requestMatchers(HttpMethod.POST, "/api/products")
                                                .hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.PUT, "/api/products/**")
                                                .hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.DELETE, "/api/products/**")
                                                .hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.POST, "/api/bills")
                                                .hasAnyRole("ADMIN", "CASHIER")
                                                .requestMatchers(HttpMethod.GET, "/api/bills/**")
                                                .hasAnyRole("ADMIN", "CASHIER")
                                                .requestMatchers("/api/stock/**")
                                                .hasRole("ADMIN")
                                                .requestMatchers("/api/dashboard/**")
                                                .hasRole("ADMIN")
                                                .anyRequest()
                                                .denyAll())
                                .exceptionHandling(errors -> errors
                                                .authenticationEntryPoint(
                                                                (request, response, exception) -> writeSecurityError(
                                                                                objectMapper, request, response, 401,
                                                                                "Authentication is required"))
                                                .accessDeniedHandler(
                                                                (request, response, exception) -> writeSecurityError(
                                                                                objectMapper, request, response, 403,
                                                                                "You do not have permission for this action")))
                                .oauth2ResourceServer(resourceServer -> resourceServer
                                                .jwt(jwt -> jwt
                                                                .jwtAuthenticationConverter(
                                                                                jwtAuthenticationConverter))
                                                .authenticationEntryPoint(
                                                                (request, response, exception) -> writeSecurityError(
                                                                                objectMapper, request, response, 401,
                                                                                "Token is missing, invalid, or expired")));

                return http.build();
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration config = new CorsConfiguration();
                config.setAllowedOriginPatterns(List.of(
                                "http://localhost:5173",
                                "https://*.onrender.com"));
                config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
                config.setAllowCredentials(false);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", config);
                return source;
        }

        private void writeSecurityError(
                        ObjectMapper objectMapper,
                        HttpServletRequest request,
                        HttpServletResponse response,
                        int status,
                        String message) throws IOException {
                response.setStatus(status);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);

                if (status == 401) {
                        response.setHeader("WWW-Authenticate", "Bearer");
                }

                ApiErrorResponse body = new ApiErrorResponse(
                                Instant.now(),
                                status,
                                message,
                                request.getRequestURI());

                objectMapper.writeValue(response.getOutputStream(), body);
        }
}