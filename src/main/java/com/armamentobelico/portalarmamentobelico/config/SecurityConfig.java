package com.armamentobelico.portalarmamentobelico.config;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;

import com.armamentobelico.portalarmamentobelico.model.Admin;
import com.armamentobelico.portalarmamentobelico.repository.AdminRepository;

@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/",
                                "/index",
                                "/login",
                                "/error",
                                "/historia",
                                "/arquivo",
                                "/assinatura",
                                "/privacidade",
                                "/aliados",
                                "/css/**",
                                "/js/**",
                                "/assets/**",
                                "/img/**",
                                "/static/**",
                                "/uploads/**",
                                "/edicoes/**",
                                "/noticias",
                                "/noticias/**",
                                "/eventos",
                                "/indique",
                                "/api/indicacoes/verificar",
                                "/api/entrevistas/buscar",
                                "/vendor/**",
                                "/favicon.ico",
                                "/robots.txt",
                                "/sitemap.xml",
                                "/webjars/**")
                        .permitAll()
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .formLogin(form -> form
                        .loginPage("/?login=required")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/admin", true)
                        .failureUrl("/?loginError=true")
                        .permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/"))
                .addFilterAfter(new CsrfTokenInitializationFilter(), CsrfFilter.class);

        return http.build();
    }

    private static final class CsrfTokenInitializationFilter extends OncePerRequestFilter {
        @Override
        protected boolean shouldNotFilter(HttpServletRequest request) {
            String contextPath = request.getContextPath();
            String path = request.getRequestURI();
            if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
                path = path.substring(contextPath.length());
            }
            return path.startsWith("/css/")
                    || path.startsWith("/js/")
                    || path.startsWith("/assets/")
                    || path.startsWith("/img/")
                    || path.startsWith("/static/")
                    || path.startsWith("/uploads/")
                    || path.startsWith("/vendor/")
                    || path.startsWith("/webjars/")
                    || "/favicon.ico".equals(path)
                    || "/robots.txt".equals(path)
                    || "/sitemap.xml".equals(path);
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request,
                HttpServletResponse response,
                FilterChain filterChain) throws ServletException, IOException {
            CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            if (csrfToken != null) {
                csrfToken.getToken();
            }
            filterChain.doFilter(request, response);
        }
    }

    @Bean
    public UserDetailsService userDetailsService(AdminRepository adminRepository) {
        return username -> adminRepository.findByUsername(username)
                .map(admin -> User.withUsername(admin.getUsername())
                        .password(admin.getPassword())
                        .roles("ADMIN")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Admin not found: " + username));
    }

    private static final int TAMANHO_MINIMO_USERNAME_ADMIN = 3;
    private static final int TAMANHO_MINIMO_SENHA_ADMIN = 12;
    private static final Set<String> SENHAS_PROIBIDAS = Set.of(
            "admin",
            "admin123",
            "admin123456",
            "admin12345678",
            "password",
            "password1234",
            "changeme",
            "123456789012",
            "armamentobelico");

    @Bean
    public CommandLineRunner defaultAdminSeeder(AdminRepository adminRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.security.admin.username:}") String adminUsername,
            @Value("${app.security.admin.password:}") String adminPassword) {
        return args -> sincronizarAdmin(adminRepository, passwordEncoder, adminUsername, adminPassword);
    }

    public static void sincronizarAdmin(AdminRepository adminRepository,
            PasswordEncoder passwordEncoder,
            String adminUsername,
            String adminPassword) {
        String usernameLimpo = adminUsername == null ? "" : adminUsername.trim();
        validarCredenciaisAdmin(usernameLimpo, adminPassword);

        Admin admin = adminRepository.findByUsername(usernameLimpo).orElse(null);
        if (admin == null) {
            admin = new Admin();
            admin.setId(UUID.randomUUID());
            admin.setUsername(usernameLimpo);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setNew(true);
            adminRepository.save(admin);
        } else if (!passwordEncoder.matches(adminPassword, admin.getPassword())) {
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setNew(false);
            adminRepository.save(admin);
        }

        // Remove contas legadas diferentes do usuário configurado que ainda usem senha fraca/padrão
        for (Admin existente : adminRepository.findAll()) {
            if (usernameLimpo.equals(existente.getUsername())) {
                continue;
            }
            String hash = existente.getPassword();
            boolean senhaLegadaFraca = hash != null
                    && (passwordEncoder.matches("admin", hash)
                            || (existente.getUsername() != null
                                    && passwordEncoder.matches(existente.getUsername(), hash)));
            if (senhaLegadaFraca) {
                adminRepository.delete(existente);
            }
        }
    }

    private static void validarCredenciaisAdmin(String username, String password) {
        if (username.isBlank() || username.length() < TAMANHO_MINIMO_USERNAME_ADMIN) {
            throw new IllegalStateException(
                    "Credencial de administrador inválida: defina APP_SECURITY_ADMIN_USERNAME com pelo menos "
                            + TAMANHO_MINIMO_USERNAME_ADMIN + " caracteres.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Credencial de administrador ausente: defina APP_SECURITY_ADMIN_PASSWORD no ambiente.");
        }
        if (!password.equals(password.trim())) {
            throw new IllegalStateException(
                    "Senha de administrador inválida: APP_SECURITY_ADMIN_PASSWORD não deve conter espaços ou quebras de linha no início ou no fim.");
        }
        if (password.length() < TAMANHO_MINIMO_SENHA_ADMIN) {
            throw new IllegalStateException(
                    "Senha de administrador fraca: APP_SECURITY_ADMIN_PASSWORD deve ter pelo menos "
                            + TAMANHO_MINIMO_SENHA_ADMIN + " caracteres.");
        }
        String senhaNormalizada = password.toLowerCase(Locale.ROOT);
        if (SENHAS_PROIBIDAS.contains(senhaNormalizada)
                || senhaNormalizada.equals(username.toLowerCase(Locale.ROOT))) {
            throw new IllegalStateException(
                    "Senha de administrador insegura: APP_SECURITY_ADMIN_PASSWORD não pode ser uma senha padrão ou igual ao usuário.");
        }
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}