package mx.itc.secmonitor.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad del dashboard.
 * Solo TÚ puedes acceder. Cambia el usuario y contraseña abajo.
 *
 * Para generar un hash BCrypt desde terminal:
 *   python3 -c "import bcrypt; print(bcrypt.hashpw(b'TU_PASS', bcrypt.gensalt()).decode())"
 * O desde Java:
 *   new BCryptPasswordEncoder().encode("TU_PASS")
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/js/**").permitAll()  // estáticos sin login
                .requestMatchers("/ws/**").permitAll()             // WebSocket sin login
                .anyRequest().authenticated()                      // todo lo demás: login
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/actual", true)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            )
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/**", "/ws/**") // API sin CSRF
            );
        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        // ─── CAMBIA ESTAS CREDENCIALES ────────────────────────────────────
        var user = User.builder()
            .username("cris")                           // tu usuario
            .password(encoder.encode("TU_PASSWORD"))   // tu contraseña
            .roles("ADMIN")
            .build();
        return new InMemoryUserDetailsManager(user);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
