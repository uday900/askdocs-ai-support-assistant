package com.darla.askdocs.service;

import com.darla.askdocs.enums.ErrorCode;
import com.darla.askdocs.exception.AskDocksException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.nio.file.Paths;

import java.util.UUID;
import java.io.IOException;
import java.io.InputStream;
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
            if (!target.startsWith(root)) {
                throw new AskDocksException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        ErrorCode.INTERNAL_SERVER_ERROR,
                        "Invalid storage path"
                );
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return target;
        } catch (IOException e) {
            throw new AskDocksException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "Could not store file",
                    e
            );
        }
    }

    public void deleteQuietly(String storagePath) {
        try { Files.deleteIfExists(Paths.get(storagePath)); } catch (IOException ignored) { }
    }

}
