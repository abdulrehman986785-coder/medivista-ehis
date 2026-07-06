package com.medivista.ehis.storage;

import com.medivista.ehis.config.EhisProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Filesystem-backed storage engine for imported clinical binary packages.
 */
@Component
public class ClinicalPackageStorage {

    private final Path root;

    public ClinicalPackageStorage(EhisProperties properties) throws IOException {
        this.root = Path.of(properties.getStorage().getRoot());
        Files.createDirectories(root);
    }

    public Path store(String format, byte[] payload) throws IOException {
        String id = UUID.randomUUID().toString();
        Path dir = root.resolve(format);
        Files.createDirectories(dir);
        Path file = dir.resolve(id + ".bin");
        Files.write(file, payload);
        return file;
    }

    public byte[] read(Path path) throws IOException {
        return Files.readAllBytes(path);
    }

}
