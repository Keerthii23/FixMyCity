package com.fixmycity.attachment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Component
public class LocalAttachmentStorage implements AttachmentStorage {
    private final Path root;

    public LocalAttachmentStorage(@Value("${app.storage.upload-dir:./var/uploads}") String uploadDirectory) {
        this.root = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    @Override
    public String store(byte[] content, String extension) throws IOException {
        Files.createDirectories(root);
        String key = UUID.randomUUID() + "." + extension;
        Path destination = root.resolve(key).normalize();
        if (!destination.startsWith(root)) throw new IOException("Invalid storage key.");
        Files.write(destination, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        return key;
    }

    @Override
    public Resource load(String storageKey) throws IOException {
        if (storageKey == null || !storageKey.matches("[a-f0-9-]{36}\\.(png|jpg|webp)")) {
            throw new IOException("Invalid attachment storage key.");
        }
        Path file = root.resolve(storageKey).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) {
            throw new IOException("Attachment content was not found.");
        }
        Resource resource = new UrlResource(file.toUri());
        if (!resource.exists() || !resource.isReadable()) throw new IOException("Attachment is not readable.");
        return resource;
    }
}
