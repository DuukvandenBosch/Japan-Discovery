package com.wanderlist.journal;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores uploaded photos on local disk under random keys. Only JPEG, PNG and WebP are accepted,
 * detected from the file's own bytes rather than the client's claimed type.
 */
@Component
public class PhotoStorage {

    public static final long MAX_BYTES = 10L * 1024 * 1024;

    private final Path root;

    public PhotoStorage(@Value("${wanderlist.storage.photos-dir:./data/photos}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
    }

    public record Stored(String key, String contentType, int size) {}

    public Stored save(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("The file is empty.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("Photos can be at most 10 MB.");
        }
        try {
            byte[] head;
            try (InputStream in = file.getInputStream()) {
                head = in.readNBytes(12);
            }
            String contentType = sniff(head)
                    .orElseThrow(() -> new IllegalArgumentException("Upload a JPEG, PNG or WebP image."));
            String key = UUID.randomUUID() + extension(contentType);
            Files.createDirectories(root);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, resolve(key), StandardCopyOption.REPLACE_EXISTING);
            }
            return new Stored(key, contentType, (int) file.getSize());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store photo", e);
        }
    }

    public Path resolve(String key) {
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Invalid photo key.");
        }
        return path;
    }

    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            // A leftover file is harmless; the database row is what matters.
        }
    }

    static Optional<String> sniff(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return Optional.of("image/jpeg");
        }
        if (b.length >= 8 && Arrays.equals(Arrays.copyOf(b, 8),
                new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'})) {
            return Optional.of("image/png");
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return Optional.of("image/webp");
        }
        return Optional.empty();
    }

    private static String extension(String contentType) {
        return switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
    }
}
