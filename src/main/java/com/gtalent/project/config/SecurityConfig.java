package com.gtalent.project.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * 正式環境 (!local)：
     * - 強制無狀態 (Stateless)，避免產生 Session Cookie 導致 CSRF 風險
     * - 帳密完全由環境變數注入，程式碼中無任何硬編碼預設值
     */
    @Bean
    @Profile("!local")
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .cors(withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index.html", "/favicon.ico", "/css/**", "/js/**", "/images/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("ADMIN", "STAFF", "TEACHER", "STUDENT")
                        .anyRequest().hasAnyRole("ADMIN", "STAFF")
                )
                .httpBasic(basic -> basic.authenticationEntryPoint((request, response, authException) ->
                        writeJsonError(response, 401, "帳號或密碼錯誤，請重新登入")
                ))
                .exceptionHandling(ex -> ex.accessDeniedHandler((request, response, accessDeniedException) ->
                        writeJsonError(response, 403, "權限不足，無法執行此操作")
                ))
                .formLogin(AbstractHttpConfigurer::disable);
        return http.build();
    }

    /** 本機開發專用：免登入，匿名使用者視為 ADMIN。請勿在正式環境啟用。 */
    @Bean
    @Profile("local")
    public SecurityFilterChain localSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(withDefaults())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .anonymous(anonymous -> anonymous.authorities("ROLE_ADMIN", "ROLE_STAFF"))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:3000}") List<String> allowedOrigins) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    /**
     * 從環境變數讀取各角色帳密（無任何硬編碼預設值）：
     * - ADMIN 為必填，缺少帳號或密碼會直接阻止應用程式啟動
     * - STAFF、TEACHER、STUDENT 為選填，需同時提供帳號與密碼才會建立該角色
     */
    @Bean
    @Profile("!local")
    public UserDetailsService userDetailsService(
            @Value("${app.security.admin-username:}") String adminUsername,
            @Value("${app.security.admin-password:}") String adminPassword,
            @Value("${app.security.staff-username:}") String staffUsername,
            @Value("${app.security.staff-password:}") String staffPassword,
            @Value("${app.security.teacher-username:}") String teacherUsername,
            @Value("${app.security.teacher-password:}") String teacherPassword,
            @Value("${app.security.student-username:}") String studentUsername,
            @Value("${app.security.student-password:}") String studentPassword,
            PasswordEncoder passwordEncoder) {

        if (!StringUtils.hasText(adminUsername) || !StringUtils.hasText(adminPassword)) {
            throw new IllegalStateException(
                    "未設定管理員帳密：請以環境變數 APP_SECURITY_ADMIN_USERNAME 與 APP_SECURITY_ADMIN_PASSWORD 提供");
        }

        List<UserDetails> users = new ArrayList<>();
        users.add(buildUser(adminUsername, adminPassword, passwordEncoder, "ADMIN", "STAFF"));

        if (StringUtils.hasText(staffUsername) && StringUtils.hasText(staffPassword)) {
            users.add(buildUser(staffUsername, staffPassword, passwordEncoder, "STAFF"));
        }
        if (StringUtils.hasText(teacherUsername) && StringUtils.hasText(teacherPassword)) {
            users.add(buildUser(teacherUsername, teacherPassword, passwordEncoder, "TEACHER"));
        }
        if (StringUtils.hasText(studentUsername) && StringUtils.hasText(studentPassword)) {
            users.add(buildUser(studentUsername, studentPassword, passwordEncoder, "STUDENT"));
        }

        return new InMemoryUserDetailsManager(users);
    }

    @Bean
    @Profile("local")
    public UserDetailsService localUserDetailsService() {
        return new InMemoryUserDetailsManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private UserDetails buildUser(String username, String password, PasswordEncoder encoder, String... roles) {
        return User.withUsername(username)
                .password(formatBcryptPassword(password, encoder))
                .roles(roles)
                .build();
    }

    /**
     * 處理密碼格式：
     * 1. 若環境變數已是 BCrypt 雜湊值 ($2a$ / $2b$ / $2y$ 開頭)，直接使用
     * 2. 若意外帶有舊版 {bcrypt} 前綴，自動剝除前綴保留純 BCrypt 雜湊
     * 3. 若環境變數給的是尚未雜湊的明文，則在記憶體載入時自動以 BCrypt 雜湊
     */
    static String formatBcryptPassword(String password, PasswordEncoder encoder) {
        if (password.startsWith("{bcrypt}")) {
            return password.substring("{bcrypt}".length());
        }
        if (password.startsWith("$2a$") || password.startsWith("$2b$") || password.startsWith("$2y$")) {
            return password;
        }
        return encoder.encode(password);
    }

    private void writeJsonError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(String.format("{\"code\":%d,\"message\":\"%s\"}", status, message));
    }
}