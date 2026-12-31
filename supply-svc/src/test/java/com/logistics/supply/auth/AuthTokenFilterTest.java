package com.logistics.supply.auth;

import com.logistics.supply.common.annotations.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that AuthTokenFilter executes exactly once per HTTP request.
 *
 * The bug: AuthTokenFilter is both a @Component (auto-registered as a servlet filter
 * by Spring Boot) and manually instantiated via @Bean in WebSecurityConfig. This creates
 * two separate instances. Despite extending OncePerRequestFilter, the filter runs twice
 * because FilterChainProxy wraps the request in a FirewalledRequest, which does not carry
 * over the "already filtered" attribute set by the outer servlet filter — causing both
 * instances to execute.
 *
 * Fix: remove @Component from AuthTokenFilter so only the @Bean instance in
 * WebSecurityConfig is registered.
 *
 * Uses @SpyBean to intercept calls on the shared JwtServiceImpl bean, which is @Autowired
 * into both AuthTokenFilter instances. validateToken() is only called inside the filter,
 * so its invocation count directly reflects how many times the filter ran.
 *
 * RED before fix (validateToken called twice), GREEN after fix (called once).
 *
 * Note: @SpyBean causes a dedicated application context for this test class, separate
 * from the shared @IntegrationTest context. This is expected and acceptable.
 */
@IntegrationTest
class AuthTokenFilterTest {

    @Autowired
    MockMvc mockMvc;

    @SpyBean
    JwtServiceImpl jwtService;

    @Test
    void shouldExecuteTokenValidationOncePerRequest() throws Exception {
        // Generate a valid token for a seeded HOD user (chulk@mail.com, role_id=3)
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "chulk@mail.com", null,
                List.of(new SimpleGrantedAuthority("ROLE_HOD")));
        String token = jwtService.generateToken(auth);

        // Reset spy interaction counts — generateToken() above must not be counted
        Mockito.clearInvocations(jwtService);

        mockMvc.perform(get("/api/requestItems/departmentHistory")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // validateToken must be called exactly once — not twice
        verify(jwtService, times(1)).validateToken(token);
    }
}
