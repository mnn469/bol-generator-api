package com.bolgen.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HexFormat;

@Component
public class JwtUtil {

    private final SecretKey secretKey;
    private final long expirationMs;

    // Reads values from application.yml at startup
    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms}") long expirationMs) {
        this.secretKey = Keys.hmacShaKeyFor(HexFormat.of().parseHex(secret));
        this.expirationMs = expirationMs;
    }

    // Called after successful login — creates a signed JWT token
    public String generateToken(String email) {
        return Jwts.builder()
                .subject(email)                                      // who this token is for
                .issuedAt(new Date())                                // when issued
                .expiration(new Date(System.currentTimeMillis() + expirationMs)) // expiry
                .signWith(secretKey)                                 // sign with our secret
                .compact();
    }

    // Extracts the email (subject) from a token
    public String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

    // Checks token is valid: signature matches AND not expired
    public boolean isTokenValid(String token, UserDetails userDetails) {
        String email = extractEmail(token);
        return email.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractClaims(token).getExpiration().before(new Date());
    }

    // Parses and verifies the token signature — throws exception if tampered
    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
