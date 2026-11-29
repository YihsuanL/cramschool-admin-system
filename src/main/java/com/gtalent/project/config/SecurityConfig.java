package com.gtalent.project.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.List;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * 正式環境：所有頁面與 API 皆需登入 (HTTP Basic)。
     * 角色限制 (如作廢重開、報表僅限 ADMIN) 由各 Controller 的 @PreAuthorize 控管。
     */
    @Bean
    @Profile("!local")
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(withDefaults())
            .authorizeHttpRequests(auth -> auth
                .anyRequest().hasAnyRole("ADMIN", "STAFF")
            )
            .httpBasic(withDefaults())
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
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://localhost:3000"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    /**
     * 帳號密碼由設定/環境變數提供，不再寫死於程式碼。
     * 管理員密碼為必填，未設定時應用程式拒絕啟動；行政人員帳號則在有設定密碼時才建立。
     */
    @Bean
    @Profile("!local")
    public UserDetailsService userDetailsService(
            @Value("${app.security.admin-username:boss}") String adminUsername,
            @Value("${app.security.admin-password:}") String adminPassword,
            @Value("${app.security.staff-username:staff}") String staffUsername,
            @Value("${app.security.staff-password:}") String staffPassword,
            PasswordEncoder passwordEncoder) {
        if (!StringUtils.hasText(adminPassword)) {
            throw new IllegalStateException(
                    "未設定管理員密碼：請以環境變數 APP_SECURITY_ADMIN_PASSWORD 提供 (或使用 local profile 進行本機開發)");
        }

        List<UserDetails> users = new ArrayList<>();
        users.add(User.withUsername(adminUsername)
                .password(encodeIfRaw(adminPassword, passwordEncoder))
                .roles("ADMIN", "STAFF")
                .build());
        if (StringUtils.hasText(staffPassword)) {
            users.add(User.withUsername(staffUsername)
                    .password(encodeIfRaw(staffPassword, passwordEncoder))
                    .roles("STAFF")
                    .build());
        }
        return new InMemoryUserDetailsManager(users);
    }

    /** local profile 不使用登入，提供空的使用者清單，避免 Spring Boot 自動產生預設帳號。 */
    @Bean
    @Profile("local")
    public UserDetailsService localUserDetailsService() {
        return new InMemoryUserDetailsManager();
    }

    /** 預設以 BCrypt 雜湊；同時可辨識 {bcrypt} 等前綴的既有雜湊值。 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** 已帶 {id} 前綴 (例如 {bcrypt}$2a$...) 視為預先雜湊值，否則視為明碼並以 BCrypt 雜湊。 */
    static String encodeIfRaw(String password, PasswordEncoder passwordEncoder) {
        if (password.startsWith("{")) {
            return password;
        }
        return passwordEncoder.encode(password);
    }
}
