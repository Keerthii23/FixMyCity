package com.fixmycity.attachment;

import com.fixmycity.attachment.dto.IssueAttachmentResponse;
import com.fixmycity.attachment.dto.IssueAttachmentPageResponse;
import com.fixmycity.audit.AuditEventService;
import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.issue.CivicIssue;
import com.fixmycity.issue.CivicIssueRepository;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class IssueAttachmentService {
    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private final IssueAttachmentRepository attachmentRepository;
    private final CivicIssueRepository issueRepository;
    private final UserAccountRepository userRepository;
    private final AttachmentStorage storage;
    private final AuditEventService auditEventService;

    public IssueAttachmentService(IssueAttachmentRepository attachmentRepository, CivicIssueRepository issueRepository,
            UserAccountRepository userRepository, AttachmentStorage storage, AuditEventService auditEventService) {
        this.attachmentRepository = attachmentRepository;
        this.issueRepository = issueRepository;
        this.userRepository = userRepository;
        this.storage = storage;
        this.auditEventService = auditEventService;
    }

    public IssueAttachmentResponse upload(Long issueId, String email, MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("An image file is required.");
        if (file.getSize() > MAX_FILE_SIZE) throw new IllegalArgumentException("Image files must be 5 MB or smaller.");
        byte[] content;
        try { content = file.getBytes(); }
        catch (IOException e) { throw new IllegalStateException("The uploaded file could not be read.", e); }
        DetectedImage image = detectImage(content);
        UserAccount actor = findEnabledUser(email);
        CivicIssue issue = findAccessibleIssue(issueId, actor);
        String originalName = sanitizeFileName(file.getOriginalFilename());
        try {
            String storageKey = storage.store(content, image.extension());
            IssueAttachment attachment = attachmentRepository.saveAndFlush(new IssueAttachment(
                    issue, actor, storageKey, originalName, image.contentType(), content.length));
            auditEventService.recordAttachmentUploaded(issue, attachment.getId(), actor);
            return toResponse(attachment);
        } catch (IOException e) {
            throw new IllegalStateException("The uploaded image could not be stored.", e);
        }
    }

    @Transactional(readOnly = true)
    public List<IssueAttachmentResponse> getAttachments(Long issueId, String email) {
        UserAccount actor = findEnabledUser(email);
        findAccessibleIssue(issueId, actor);
        return attachmentRepository.findAllByIssue_IdOrderByCreatedAtAsc(issueId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public IssueAttachmentPageResponse getAttachmentsPage(Long issueId, String email, int page, int size) {
        if (page < 0) throw new IllegalArgumentException("Page index cannot be negative.");
        if (size < 1 || size > 100) throw new IllegalArgumentException("Page size must be between 1 and 100.");
        UserAccount actor = findEnabledUser(email);
        findAccessibleIssue(issueId, actor);
        Page<IssueAttachment> result = attachmentRepository.findAllByIssue_Id(issueId,
                PageRequest.of(page, size, Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"))));
        List<IssueAttachmentResponse> items = result.getContent().stream().map(this::toResponse).toList();
        return new IssueAttachmentPageResponse(items, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages(), result.isFirst(), result.isLast());
    }

    @Transactional(readOnly = true)
    public DownloadedAttachment download(Long issueId, Long attachmentId, String email) {
        UserAccount actor = findEnabledUser(email);
        findAccessibleIssue(issueId, actor);
        IssueAttachment attachment = attachmentRepository.findByIdAndIssue_Id(attachmentId, issueId)
                .orElseThrow(() -> new ResourceNotFoundException("The requested attachment was not found."));
        try {
            return new DownloadedAttachment(storage.load(attachment.getStorageKey()), attachment.getContentType(),
                    attachment.getOriginalFileName());
        } catch (IOException e) {
            throw new ResourceNotFoundException("The requested attachment content was not found.");
        }
    }

    private CivicIssue findAccessibleIssue(Long issueId, UserAccount actor) {
        CivicIssue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("The requested issue was not found."));
        boolean allowed = actor.getRole() == UserRole.SYSTEM_ADMIN
                || (actor.getRole() == UserRole.CITIZEN && issue.getReporter().getId().equals(actor.getId()))
                || (actor.getRole() == UserRole.EMPLOYEE && issue.getAssignedEmployee() != null
                    && issue.getAssignedEmployee().getId().equals(actor.getId()))
                || (actor.getRole() == UserRole.DEPARTMENT_ADMIN && actor.getDepartment() != null
                    && issue.getAssignedDepartment() != null
                    && issue.getAssignedDepartment().getId().equals(actor.getDepartment().getId()));
        if (!allowed) throw new ResourceNotFoundException("The requested issue was not found.");
        return issue;
    }

    private UserAccount findEnabledUser(String email) {
        return userRepository.findByEmailIgnoreCase(email).filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
    }

    private DetectedImage detectImage(byte[] bytes) {
        if (bytes.length >= 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50
                && bytes[2] == 0x4e && bytes[3] == 0x47 && bytes[4] == 0x0d
                && bytes[5] == 0x0a && bytes[6] == 0x1a && bytes[7] == 0x0a) {
            return new DetectedImage("png", "image/png");
        }
        if (bytes.length >= 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8
                && (bytes[2] & 0xff) == 0xff) return new DetectedImage("jpg", "image/jpeg");
        if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return new DetectedImage("webp", "image/webp");
        }
        throw new IllegalArgumentException("Only valid PNG, JPEG, and WebP images are supported.");
    }

    private String sanitizeFileName(String fileName) {
        String supplied = fileName == null ? "image" : fileName.replace('\\', '/');
        String name = supplied.substring(supplied.lastIndexOf('/') + 1)
                .replaceAll("[^A-Za-z0-9._ -]", "_").trim();
        if (name.isBlank() || name.length() > 255) throw new IllegalArgumentException("The image file name is invalid.");
        return name;
    }

    private IssueAttachmentResponse toResponse(IssueAttachment attachment) {
        return new IssueAttachmentResponse(attachment.getId(), attachment.getIssue().getId(),
                attachment.getUploadedBy().getId(), attachment.getOriginalFileName(), attachment.getContentType(),
                attachment.getFileSize(), attachment.getCreatedAt());
    }

    private record DetectedImage(String extension, String contentType) { }
    public record DownloadedAttachment(Resource resource, String contentType, String fileName) { }
}
