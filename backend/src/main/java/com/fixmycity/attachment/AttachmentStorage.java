package com.fixmycity.attachment;

import org.springframework.core.io.Resource;
import java.io.IOException;

public interface AttachmentStorage {
    String store(byte[] content, String extension) throws IOException;
    Resource load(String storageKey) throws IOException;
}
