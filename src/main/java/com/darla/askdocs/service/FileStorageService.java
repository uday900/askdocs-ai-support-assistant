package com.darla.askdocs.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.nio.file.Paths;

import java.util.UUID;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

@Service
public class FileStorageService {

    private final Path root;

    public FileStorageService(@Value("${askdocs.storage.path}") String path) {
        this.root = Paths.get(path).toAbsolutePath().normalize();
    }

    public Path save(UUID companyId, UUID documentId, String extension, MultipartFile file) {
        try {
            Path dir = root.resolve(companyId.toString());
            Files.createDirectories(dir);
            Path target = dir.resolve(documentId + extension).normalize();
            if (!target.startsWith(root)) throw new IllegalStateException("Invalid storage path");
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return target;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store file", e);
        }
    }

    public void deleteQuietly(String storagePath) {
        try { Files.deleteIfExists(Paths.get(storagePath)); } catch (IOException ignored) { }
    }

}
