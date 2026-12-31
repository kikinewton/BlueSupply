package com.logistics.supply.service;

import com.logistics.supply.common.annotations.IntegrationTest;
import com.logistics.supply.dto.NotificationDataDto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@IntegrationTest
class NotificationDataServiceTest {

    @Autowired
    NotificationDataService notificationDataService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Regression guard — confirms the null-auth guard behaves safely.
     *
     * Before the fix: getNotificationData(null) crashes into the @Cacheable SpEL key
     * evaluation (authentication.getName() on null), which throws SpelEvaluationException.
     * That exception is swallowed by the try/catch, so null is returned — but an ERROR
     * is logged and the Spring cache machinery is exercised unnecessarily.
     *
     * After the fix: an early null check returns null before any service call is made.
     * Either way the method must not propagate an exception to the caller.
     */
    @Test
    void shouldReturnNullWhenAuthenticationIsNull() {
        assertDoesNotThrow(() -> {
            NotificationDataDto result = notificationDataService.getNotificationData(null, Pageable.unpaged());
            assertNull(result);
        });
    }

    /**
     * Regression guard — a fully authenticated user must receive a non-null response.
     * Uses a seeded General Manager (gm@test.com, role_id=4 → ROLE_GENERAL_MANAGER)
     * from init_script.sql. Verifies the happy path is unbroken after any auth changes.
     */
    @Test
    void shouldReturnNotificationDataForAuthenticatedGeneralManager() {
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "gm@test.com", null,
                List.of(new SimpleGrantedAuthority("ROLE_GENERAL_MANAGER")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        NotificationDataDto result = notificationDataService.getNotificationData(auth, Pageable.unpaged());

        assertNotNull(result);
    }
}
