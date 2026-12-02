package cl.duoc.agroalerta.agroalerta_backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {
    private final JwtFilter jwtFilter;

    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro").permitAll()
                // Solo el supervisor ve el detalle numerico historico y registra lecturas
                .requestMatchers(HttpMethod.POST, "/api/lecturas").hasRole("SUPERVISOR")
                .requestMatchers(HttpMethod.GET, "/api/estaciones/*/lecturas").hasRole("SUPERVISOR")
                // Cada rol tiene su funcion: tecnico cambia estado de sensores, supervisor maneja actuadores, gerente ve el resumen
                .requestMatchers(HttpMethod.PUT, "/api/estaciones/*/sensores/*/estado").hasRole("TECNICO")
                .requestMatchers(HttpMethod.PATCH, "/api/actuadores/*").hasRole("SUPERVISOR")
                .requestMatchers(HttpMethod.GET, "/api/resumen").hasRole("GERENTE")
                .anyRequest().authenticated())
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
