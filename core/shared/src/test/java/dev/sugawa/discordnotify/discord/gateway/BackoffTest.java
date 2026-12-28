package dev.sugawa.discordnotify.discord.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class BackoffTest {
    @Test
    void growsUntilConnectionWasStable() {
        Backoff backoff = new Backoff(GatewayTimings.STANDARD);
        List<Long> delays = Stream.generate(() -> backoff.next(Duration.ofMinutes(9)))
                .limit(9)
                .map(Duration::getSeconds)
                .collect(Collectors.toList());
        assertEquals(Arrays.asList(1L, 2L, 4L, 8L, 16L, 32L, 64L, 120L, 120L), delays);
        assertEquals(Duration.ofSeconds(1), backoff.next(Duration.ofMinutes(10)));
    }
}
