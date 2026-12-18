package com.fixmycity.attachment;

import com.fixmycity.attachment.dto.IssueAttachmentResponse;
import com.fixmycity.attachment.dto.IssueAttachmentPageResponse;
import jakarta.validation.constraints.NotNull;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/api/v1/issues/{issueId}/attachments")
public class IssueAttachmentController {
    private final IssueAttachmentService attachmentService;
    public IssueAttachmentController(IssueAttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<IssueAttachmentResponse> upload(@PathVariable Long issueId,
            @AuthenticationPrincipal Jwt jwt, @RequestPart("file") @NotNull MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(attachmentService.upload(issueId, jwt.getSubject(), file));
    }

    @GetMapping
    public List<IssueAttachmentResponse> getAttachments(@PathVariable Long issueId,
            @AuthenticationPrincipal Jwt jwt) {
        return attachmentService.getAttachments(issueId, jwt.getSubject());
    }

    @GetMapping("/page")
    public IssueAttachmentPageResponse getAttachmentsPage(@PathVariable Long issueId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return attachmentService.getAttachmentsPage(issueId, jwt.getSubject(), page, size);
    }

    @GetMapping("/{attachmentId}/content")
    public ResponseEntity<Resource> download(@PathVariable Long issueId, @PathVariable Long attachmentId,
            @AuthenticationPrincipal Jwt jwt) {
        IssueAttachmentService.DownloadedAttachment attachment =
                attachmentService.download(issueId, attachmentId, jwt.getSubject());
        ContentDisposition disposition = ContentDisposition.attachment().filename(attachment.fileName()).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(attachment.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(attachment.resource());
    }
}
