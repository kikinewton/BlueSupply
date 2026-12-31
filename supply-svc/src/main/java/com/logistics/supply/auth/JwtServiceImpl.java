package com.logistics.supply.auth;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SecurityException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.CertificateException;
import java.util.Date;
import javax.crypto.SecretKey;

@Getter
@Service
@Slf4j
@RequiredArgsConstructor
public class JwtServiceImpl implements JwtService {

  private final JwtConfig jwtConfig;
  @Value("${security.jwt.key-store-password}")
  String SECRET;
  @Value("${jwt.validityInSeconds}")
  long validityInSeconds;
  private KeyStore keyStore;
  private SecretKey signingKey;

  public String generateToken(Authentication authentication) {
    String subject = authentication.getName();
    return Jwts.builder()
        .subject(subject)
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + validityInSeconds * 1000))
        .signWith(signingKey)
        .compact();
  }

  @PostConstruct
  public void init() throws CertificateException, IOException, NoSuchAlgorithmException {
    this.signingKey = Keys.hmacShaKeyFor(jwtConfig.getSecretKey().getBytes(StandardCharsets.UTF_8));
    try {
      this.keyStore = KeyStore.getInstance("JKS");
      InputStream resourceAsStream = getClass().getResourceAsStream("/bsupply.jks");
      keyStore.load(resourceAsStream, SECRET.toCharArray());
    } catch (KeyStoreException e) {
      log.error("Failed to load keystore", e);
    }
  }

  private PrivateKey getPrivateKey() {
    try {
      return (PrivateKey) keyStore.getKey("bsupply", SECRET.toCharArray());
    } catch (KeyStoreException | NoSuchAlgorithmException | UnrecoverableKeyException e) {
      try {
        throw new KeyException("Exception occurred while retrieving private key from keystore");
      } catch (KeyException ex) {
        log.error("Failed to retrieve private key from keystore", ex);
      }
      return null;
    }
  }

  private PublicKey getPublicKey() throws Exception {
    try {
      return keyStore.getCertificate("bsupply").getPublicKey();
    } catch (KeyStoreException e) {
      throw new KeyException("Exception occurred while retrieving public key from keystore");
    }
  }

  public String getUserNameFromJwtToken(String token) {
    return Jwts.parser()
        .verifyWith(signingKey)
        .build()
        .parseSignedClaims(token)
        .getPayload()
        .getSubject();
  }

  @Override
  public boolean validateToken(String authToken) {
    try {
      Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(authToken);
      return true;
    } catch (SecurityException e) {
      log.error("Invalid JWT signature: {}", e.getMessage());
    } catch (MalformedJwtException e) {
      log.error("Invalid JWT token: {}", e.getMessage());
    } catch (UnsupportedJwtException e) {
      log.error("JWT token is unsupported: {}", e.getMessage());
    } catch (IllegalArgumentException e) {
      log.error("JWT claims string is empty: {}", e.getMessage());
    }
    // ExpiredJwtException is intentionally NOT caught here — it propagates to
    // AuthTokenFilter's outer catch, which explicitly returns 401.
    return false;
  }
}
