package com.cartify.security;

import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SensitiveRateLimitTest {
    @Test void capsAndResetsEachPeerWindow() {
        Clock clock = mock(Clock.class);
        when(clock.instant()).thenReturn(Instant.ofEpochSecond(3));
        var limiter = new SensitiveRateLimit(clock, 2);
        assertTrue(limiter.allow("first"));
        assertTrue(limiter.allow("first"));
        assertFalse(limiter.allow("first"));
        assertTrue(limiter.allow("second"));
        when(clock.instant()).thenReturn(Instant.ofEpochSecond(63));
        assertTrue(limiter.allow("first"));
    }
}
