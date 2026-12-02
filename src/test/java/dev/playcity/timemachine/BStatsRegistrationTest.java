package dev.playcity.timemachine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;

class BStatsRegistrationTest {
    @Test
    void loadsTheRegistrationFromThePluginResources() throws IOException {
        assertEquals(35847, BStatsRegistration.projectId());
    }

    @Test
    void distinguishesUnregisteredBuildsFromRegisteredBuilds() {
        assertEquals(0, BStatsRegistration.parseId("0"));
        assertEquals(42, BStatsRegistration.parseId("42"));
        for (String value : List.of("", "-1", "1.5", "unregistered", "2147483648")) {
            assertThrows(IllegalArgumentException.class, () -> BStatsRegistration.parseId(value));
        }
    }
}
