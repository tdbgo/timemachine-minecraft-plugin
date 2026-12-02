package dev.playcity.timemachine;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class BStatsRegistration {
    private BStatsRegistration() {
    }

    static int projectId() throws IOException {
        try (InputStream input = BStatsRegistration.class.getResourceAsStream("bstats-id.txt")) {
            if (input == null) {
                throw new IOException("Missing bundled bStats registration.");
            }
            return parseId(new String(input.readAllBytes(), StandardCharsets.US_ASCII).trim());
        }
    }

    static int parseId(String value) {
        if (!value.matches("0|[1-9][0-9]*")) {
            throw new IllegalArgumentException("Invalid bundled bStats project ID.");
        }
        return Integer.parseInt(value);
    }
}
