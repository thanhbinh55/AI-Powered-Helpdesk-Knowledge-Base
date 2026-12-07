package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.hcmus.helpdesk.knowledge.port.FileStoragePort;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.time.Instant;
import java.util.Set;

/** Stores source files outside web resources, rejecting paths and symbolic links. */
@Component
public class LocalPrivateFileStorageAdapter implements FileStoragePort {
    private static final Logger log = LoggerFactory.getLogger(LocalPrivateFileStorageAdapter.class);
    private final Path root;

    public LocalPrivateFileStorageAdapter(@Value("${app.storage.knowledge-dir:./storage/knowledge}") String directory)
            throws IOException {
        root = Path.of(directory).toAbsolutePath().normalize();
        Files.createDirectories(root);
        if (Files.isSymbolicLink(root)) throw new IOException("Storage directory must not be a symbolic link");
    }

    @Override
    public void store(String key, InputStream data) throws IOException {
        Path target = resolve(key);
        try (var output = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            try {
                data.transferTo(output);
            } catch (IOException exception) {
                Files.deleteIfExists(target);
                throw exception;
            }
        }
    }

    @Override
    public InputStream read(String key) throws IOException {
        return Files.newInputStream(resolve(key), LinkOption.NOFOLLOW_LINKS);
    }

    @Override
    public void deleteQuietly(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException exception) {
            log.warn("Could not remove private document file {}", key);
        }
    }

    private Path resolve(String key) {
        if (key == null || !key.matches("[a-zA-Z0-9-]{1,100}")) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        return root.resolve(key);
    }

    /** Removes files left by interrupted uploads after a grace period for active requests. */
    public void removeOrphans(Set<String> referencedKeys, Instant cutoff) throws IOException {
        try (var files = Files.list(root)) {
            for (Path file : files.toList()) {
                String key = file.getFileName().toString();
                if (key.matches("[a-zA-Z0-9-]{1,100}") && !referencedKeys.contains(key)
                        && Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                        && Files.getLastModifiedTime(file, LinkOption.NOFOLLOW_LINKS).toInstant().isBefore(cutoff)) {
                    deleteQuietly(key);
                }
            }
        }
    }
}
