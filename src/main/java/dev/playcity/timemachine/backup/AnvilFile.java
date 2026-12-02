package dev.playcity.timemachine.backup;

import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record AnvilFile(int regionX, int regionZ) {
    private static final Pattern NAME = Pattern.compile("([rc])\\.(-?\\d+)\\.(-?\\d+)\\.(mca|mcc)");
    private static final int SECTOR = 4096;

    public static AnvilFile parse(String name) {
        Matcher match = NAME.matcher(name);
        if (!match.matches()) {
            throw new IllegalArgumentException("Invalid Anvil filename: " + name);
        }
        int x = Integer.parseInt(match.group(2));
        int z = Integer.parseInt(match.group(3));
        if (name.equals("r." + x + "." + z + ".mca")) {
            return new AnvilFile(x, z);
        }
        if (name.equals("c." + x + "." + z + ".mcc")) {
            return new AnvilFile(Math.floorDiv(x, 32), Math.floorDiv(z, 32));
        }
        throw new IllegalArgumentException("Invalid Anvil filename: " + name);
    }

    static boolean matches(String relativePath, String directory, int x, int z) {
        if (!relativePath.startsWith(directory + "/")) {
            return false;
        }
        try {
            return parse(relativePath.substring(directory.length() + 1)).equals(new AnvilFile(x, z));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    static List<String> missingCompanions(Path file, String relativePath, Set<String> available) throws IOException {
        int separator = relativePath.lastIndexOf('/') + 1;
        String directory = relativePath.substring(0, separator);
        AnvilFile region = parse(relativePath.substring(separator));
        List<String> missing = new ArrayList<>();
        try (FileChannel input = FileChannel.open(file, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
            long size = input.size();
            if (size < 2L * SECTOR) {
                return missing;
            }
            ByteBuffer locations = ByteBuffer.allocate(SECTOR);
            readAt(input, locations, 0);
            ByteBuffer prefix = ByteBuffer.allocate(5);
            for (int slot = 0; slot < 1024; slot++) {
                int location = locations.getInt();
                if (location == 0) {
                    continue;
                }
                int sector = location >>> 8;
                if (sector < 2 || (long) sector * SECTOR + 5 > size) {
                    throw new IOException("Invalid Anvil sector in " + relativePath + " at slot " + slot);
                }
                readAt(input, prefix, (long) sector * SECTOR);
                if ((prefix.get(4) & 0x80) != 0) {
                    long x = (long) region.regionX() * 32 + slot % 32;
                    long z = (long) region.regionZ() * 32 + slot / 32;
                    String companion = directory + "c." + x + "." + z + ".mcc";
                    if (!available.contains(companion)) {
                        missing.add(companion);
                    }
                }
            }
        }
        return missing;
    }

    private static void readAt(FileChannel input, ByteBuffer buffer, long offset) throws IOException {
        buffer.clear();
        while (buffer.hasRemaining()) {
            if (input.read(buffer, offset + buffer.position()) < 0) {
                throw new EOFException("Incomplete Anvil region header");
            }
        }
        buffer.flip();
    }
}
