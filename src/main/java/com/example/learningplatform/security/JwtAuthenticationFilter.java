package com.example.learningplatform.security;

import com.example.learningplatform.service.JwtService;
import com.nimbusds.jwt.JWTClaimsSet;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Collections;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        String requestURI = request.getRequestURI();
     // 🌟 1. 靜態資源、根路徑與前端檔案【靜音通道】
        // 這些請求不帶 Token 是絕對合法的，直接放行，完全不印 Log 污染控制台
        if (requestURI.equals("/") || 
            requestURI.endsWith(".css") || 
            requestURI.endsWith(".js") || 
            requestURI.endsWith(".html") || 
            requestURI.equals("/favicon.ico")) {
            
            filterChain.doFilter(request, response);
            return; // 核心阻斷：不往下走後續的日誌輸出
        }
        
        String authHeader = request.getHeader("Authorization");
        
     // 🌟 2. 針對「未攜帶護照」的 API 請求（例如公開的 /api/auth/login）
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
        	
        	// 只有在真的去叫業務 API 時，才淡淡地印出一行訪客提示即可，不印大框線
            if (requestURI.startsWith("/api/")) {
                System.out.println("👁️ [JWT 訪客] 匿名存取公開端點: " + request.getMethod() + " " + requestURI);
            }
            
            // 💡 關鍵修正：不要自己手動 new AnonymousAuthenticationToken，容易因為 Key 對不上造成 403！
            // 只要維持上下文乾淨，直接放行，後面的 SecurityConfig.permitAll() 就能發揮免死金牌的效果。
            if (SecurityContextHolder.getContext().getAuthentication() != null) {
                SecurityContextHolder.clearContext();
            }
            
            filterChain.doFilter(request, response);
            return;
        }
        
     // 🌟 3. 針對「有攜帶護照」的正常業務 API 請求
        String token = authHeader.substring(7); 
        try {
            JWTClaimsSet claims = jwtService.validateAndParseToken(token);
            String username = claims.getSubject();
            String role = claims.getStringClaim("role");

            if (role != null && !role.startsWith("ROLE_")) {
                role = "ROLE_" + role;
            }

            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    username,
                    null,
                    Collections.singletonList(new SimpleGrantedAuthority(role))
            );
            
            SecurityContextHolder.getContext().setAuthentication(authentication);
            
         // 💡 核心優化：將原本洗版的多行提示，濃縮成乾淨優雅的單行
         // 把 requestURI 加進去，讓每一行都有獨一無二的身分證！
            System.out.println("🔑 [JWT 認證] 用戶 【" + username + "】 通過大門 ➡️ 目的地: " + request.getMethod() + " " + requestURI);
            
        } catch (Exception e) {
        	System.err.println("❌ [JWT 失敗] " + request.getMethod() + " " + requestURI + " 護照校驗異常！原因: " + e.getMessage());
            SecurityContextHolder.clearContext();
        }
        
        filterChain.doFilter(request, response);
    }
}