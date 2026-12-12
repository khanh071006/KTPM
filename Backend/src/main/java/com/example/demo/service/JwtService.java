package com.example.demo.service;

import java.security.SecureRandom;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/**
 * Tạo và đọc JWT đăng nhập.
 * Khóa ký lấy từ biến môi trường JWT_SECRET (chuỗi Base64, tối thiểu 32 byte), không ghi cứng trong mã nguồn.
 * Nếu chưa đặt JWT_SECRET, hệ thống tự sinh khóa ngẫu nhiên mỗi lần khởi động: token cũ hết hiệu lực sau khi khởi động lại.
 */
@Service
public class JwtService {
    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final SecretKey secretKey;
    private final long jwtExpiration;

    /**
     * @param secret        khóa ký Base64 lấy từ app.jwt.secret; để trống thì sinh khóa ngẫu nhiên
     * @param jwtExpiration thời hạn token tính bằng mili giây, lấy từ app.jwt.expiration
     */
    public JwtService(@Value("${app.jwt.secret:}") String secret,
                      @Value("${app.jwt.expiration:3600000}") long jwtExpiration) {
        if (secret == null || secret.isBlank()) {
            byte[] random = new byte[32];
            new SecureRandom().nextBytes(random);
            this.secretKey = Keys.hmacShaKeyFor(random);
            log.warn("Chưa đặt JWT_SECRET: dùng khóa ký ngẫu nhiên, token sẽ mất hiệu lực khi khởi động lại.");
        } else {
            this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret.trim()));
        }
        this.jwtExpiration = jwtExpiration;
    }

    /** Tạo token cho tài khoản kèm quyền (ROLE_ADMIN hoặc ROLE_USER). */
    public String generateToken(String username, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", role);
        return Jwts.builder()
                .claims(claims)
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    /** Lấy tên đăng nhập trong token; ném lỗi nếu token sai chữ ký hoặc hết hạn. */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /** Lấy quyền ghi trong token; ném lỗi nếu token sai chữ ký hoặc hết hạn. */
    public String extractRole(String token) {
        return extractClaim(token, claims -> claims.get("role", String.class));
    }

    /** Kiểm tra chữ ký, hạn dùng rồi đọc một thông tin trong token. */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return claimsResolver.apply(claims);
    }
}
