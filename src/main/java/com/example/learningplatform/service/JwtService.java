package com.example.learningplatform.service;

import com.example.learningplatform.security.KeyUtil;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.stereotype.Service;
import java.util.Date;

@Service
public class JwtService {

    // 設定簽名專用的密鑰（必須為 32 bytes / 256 bits 以上的字串）
    private static final String SIGNING_SECRET = "9z$B&E)H@McQfTjWnZr4u7x!A%C*F-JaNdRgUkXp2s5v8y/B?E(G+KbPeShVmYq3";
    // Token 有效期設定為 24 小時
    private static final long EXPIRATION_TIME = 24 * 60 * 60 * 1000L;

    /**
     * 根據登入用戶的帳號與角色，簽發 JWT 護照 (Token)
     */
    public String generateToken(String username, String role) {
        try {
            // 建立聲明主體 ClaimsSet
            JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                    .subject(username)
                    .claim("role", role)
                    .issueTime(new Date())
                    .expirationTime(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                    .build();

            // 調用你提供的 KeyUtil 進行 HS256 簽名
            SignedJWT signedJWT = KeyUtil.signWithSecret(claimsSet, SIGNING_SECRET);
            return signedJWT.serialize();
        } catch (Exception e) {
            throw new RuntimeException("JWT 簽章核發失敗！", e);
        }
    }

    /**
     * 驗證並解析傳入的 JWT Token，成功則回傳其 ClaimsSet
     */
    public JWTClaimsSet validateAndParseToken(String token) {
        try {
            // 1. 調用你提供的 KeyUtil 驗證簽章是否合法
            boolean isValid = KeyUtil.verifyJWTSignature(token, SIGNING_SECRET);
            if (!isValid) {
                throw new RuntimeException("Token 簽章無效，已被惡意篡改！");
            }

            // 2. 解析並檢查是否過期
            SignedJWT signedJWT = SignedJWT.parse(token);
            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            if (new Date().after(claims.getExpirationTime())) {
                throw new RuntimeException("Token 已過期，請重新登入！");
            }

            return claims;
        } catch (Exception e) {
            throw new RuntimeException("JWT 令牌校驗失敗: " + e.getMessage());
        }
    }
}