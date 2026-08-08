package com.example.learningplatform.config;

import com.example.learningplatform.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.Collections;

@Configuration
public class SecurityConfig {
	
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // 1. CORS 配置修正：引導至下方標準配置源，或精準限制前端網域
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            
            // 2. 禁用 CSRF
            .csrf(csrf -> csrf.disable()) 
            
            // 3. 強制設定無狀態處理 (Stateless)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            
            // 🚨 4. 設定權限調度
            .authorizeHttpRequests(auth -> auth
                // 白名單放行
                .requestMatchers("/", "/index.html", "/styles.css", "/app.js", "/favicon.ico").permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/auth/**").permitAll() 

                // 強制規定：只要是發往 /api/admin/ 的任何請求 (GET, POST, PUT, DELETE)，必須具備 ADMIN 權限！
                .requestMatchers("/api/admin/**").hasAnyAuthority("ADMIN", "ROLE_ADMIN")
                
                // 🌟 全面開放所有基礎查詢的 GET 權限，讓訪客一進來就看得到課
                .requestMatchers(HttpMethod.GET, "/api/users", "/api/users/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/courses", "/api/courses/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/teachers", "/api/teachers/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/students", "/api/students/**").permitAll()

                // 使用者帳戶變更特權
                .requestMatchers("/api/auth/login", "/api/auth/register").permitAll() 
                .requestMatchers(HttpMethod.POST, "/api/users/**").hasAnyAuthority("ADMIN", "ROLE_ADMIN") 
                .requestMatchers(HttpMethod.POST, "/api/teachers/**").hasAnyAuthority("ADMIN", "ROLE_ADMIN") 
 
                .requestMatchers(HttpMethod.DELETE, "/api/users/**").hasAnyAuthority("ADMIN", "ROLE_ADMIN")
                // PUT 權限解放！只要是已登入成功的人，都可以修改自己的 Profile！
                .requestMatchers(HttpMethod.PUT, "/api/users/**").authenticated()
                
                // 課程管理特權
                .requestMatchers(HttpMethod.POST, "/api/courses", "/api/courses/**").hasAnyAuthority("ADMIN", "TEACHER", "ROLE_ADMIN", "ROLE_TEACHER") 
                .requestMatchers(HttpMethod.PUT, "/api/courses/**").hasAnyAuthority("ADMIN", "TEACHER", "ROLE_ADMIN", "ROLE_TEACHER")
                .requestMatchers(HttpMethod.DELETE, "/api/courses/**").hasAnyAuthority("ADMIN", "TEACHER", "ROLE_ADMIN", "ROLE_TEACHER")
                
                // 師資庫管理特權
                .requestMatchers(HttpMethod.POST, "/api/teachers/**").hasAnyAuthority("ADMIN", "ROLE_ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/teachers/**").hasAnyAuthority("ADMIN", "ROLE_ADMIN")
                
                // 學生選課行為防禦
                .requestMatchers(HttpMethod.POST, "/api/students/*/courses/*").hasAnyAuthority("STUDENT", "ADMIN", "ROLE_STUDENT", "ROLE_ADMIN")
                
                // 其餘所有請求都必須認證
                .anyRequest().authenticated()
            )
            
            // 加入 JWT 過濾器
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        
        // 🎯 精準指明前端來源，完美適配 allowCredentials(true)
        configuration.setAllowedOrigins(Arrays.asList("http://localhost:5173", "http://127.0.0.1:5173")); 
        
        // 放行所有戰術方法與 Header 欄位
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS")); 
        configuration.setAllowedHeaders(Arrays.asList("*")); // 🌟 改為放行所有自訂與系統請求頭
        configuration.setExposedHeaders(Arrays.asList("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true); 

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration); 
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return NoOpPasswordEncoder.getInstance();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}