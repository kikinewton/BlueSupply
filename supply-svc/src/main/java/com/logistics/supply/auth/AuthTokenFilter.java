package com.logistics.supply.auth;


import io.jsonwebtoken.ExpiredJwtException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * JWT authentication filter. Registered only via WebSecurityConfig.authenticationJwtTokenFilter()
 * — NOT annotated with @Component to prevent double-registration as a servlet filter.
 */
@Slf4j
public class AuthTokenFilter extends OncePerRequestFilter {

  @Autowired
  AppUserDetailsService userDetailsService;
  @Autowired
  JwtServiceImpl jwtService;

  @Override
  protected void doFilterInternal(
      HttpServletRequest httpServletRequest,
      HttpServletResponse httpServletResponse,
      FilterChain filterChain)
      throws ServletException, IOException {
    try {

      String jwt = parseJwt(httpServletRequest);
      if (!org.springframework.util.StringUtils.hasText(jwt) || !this.jwtService.validateToken(jwt)) {
        filterChain.doFilter(httpServletRequest, httpServletResponse);
        return;
      }

      String username = null;
      try {
        username = jwtService.getUserNameFromJwtToken(jwt);
      } catch (Exception e) {
        log.error("Could not extract username from JWT: {}", e.getMessage());
      }

      if (username == null) {
        filterChain.doFilter(httpServletRequest, httpServletResponse);
        return;
      }

      UserDetails userDetails = userDetailsService.loadUserByUsername(username);
      UsernamePasswordAuthenticationToken authentication =
          new UsernamePasswordAuthenticationToken(
              userDetails, null, userDetails.getAuthorities());
      authentication.setDetails(
          new WebAuthenticationDetailsSource().buildDetails(httpServletRequest));

      SecurityContextHolder.getContext().setAuthentication(authentication);

      filterChain.doFilter(httpServletRequest, httpServletResponse);

    } catch (ExpiredJwtException eje) {
      log.warn("Expired JWT for user {}: {}", eje.getClaims().getSubject(), eje.getMessage());
      httpServletResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }
  }

  private String parseJwt(HttpServletRequest request) {
    String headerAuth = request.getHeader("Authorization");
    if (org.springframework.util.StringUtils.hasText(headerAuth) && headerAuth.startsWith("Bearer ")) {
      return headerAuth.substring(7);
    }
    return null;
  }
}
