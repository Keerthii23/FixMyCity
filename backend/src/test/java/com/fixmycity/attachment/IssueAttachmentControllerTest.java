package com.fixmycity.attachment;

import com.fixmycity.audit.AuditAction;
import com.fixmycity.audit.AuditEventRepository;
import com.fixmycity.category.IssueCategory;
import com.fixmycity.category.IssueCategoryRepository;
import com.fixmycity.department.Department;
import com.fixmycity.department.DepartmentRepository;
import com.fixmycity.issue.CivicIssue;
import com.fixmycity.issue.CivicIssueRepository;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IssueAttachmentControllerTest {
    private static final Path STORAGE = Path.of("./target/test-attachment-storage").toAbsolutePath().normalize();
    private static final byte[] PNG_HEADER = new byte[] {
            (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
    };

    @DynamicPropertySource
    static void configureStorage(DynamicPropertyRegistry registry) {
        registry.add("app.storage.upload-dir", () -> STORAGE.toString());
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository users;
    @Autowired private IssueCategoryRepository categories;
    @Autowired private DepartmentRepository departments;
    @Autowired private CivicIssueRepository issues;
    @Autowired private IssueAttachmentRepository attachments;
    @Autowired private AuditEventRepository auditEvents;
    @Autowired private PasswordEncoder encoder;

    @Test
    void issueOwnerCanUploadListAndDownloadAnImageWithSafeStoredName() throws Exception {
        UserAccount citizen = createUser();
        CivicIssue issue = createIssue(citizen);
        MockMultipartFile file = new MockMultipartFile("file", "../../proof.png", "image/png", PNG_HEADER);

        mockMvc.perform(multipart("/api/v1/issues/{issueId}/attachments", issue.getId())
                        .file(file)
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFileName").value("proof.png"))
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.fileSize").value(8));

        var saved = attachments.findAllByIssue_IdOrderByCreatedAtAsc(issue.getId()).get(0);
        assertEquals(1, auditEvents.countByActor_IdAndAction(citizen.getId(), AuditAction.ISSUE_ATTACHMENT_UPLOADED));

        mockMvc.perform(get("/api/v1/issues/{issueId}/attachments", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(saved.getId()));

        mockMvc.perform(get("/api/v1/issues/{issueId}/attachments/{attachmentId}/content", issue.getId(), saved.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Cache-Control", "no-store"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")));
    }

    @Test
    void assignedEmployeeCanUploadWorkEvidenceForTheirIssue() throws Exception {
        UserAccount citizen = createUser();
        Department department = createDepartment();
        UserAccount employee = createEmployee(department);
        CivicIssue issue = createIssue(citizen);
        issue.assignTo(employee);
        issues.saveAndFlush(issue);
        MockMultipartFile file = new MockMultipartFile("file", "resolution.png", "image/png", PNG_HEADER);

        mockMvc.perform(multipart("/api/v1/issues/{issueId}/attachments", issue.getId())
                        .file(file).with(jwt().jwt(token -> token.subject(employee.getEmail()))
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.uploadedById").value(employee.getId()))
                .andExpect(jsonPath("$.originalFileName").value("resolution.png"));
    }

    @Test
    void anotherEmployeeCannotUploadEvidenceToAnIssueTheyDoNotOwn() throws Exception {
        UserAccount citizen = createUser();
        Department department = createDepartment();
        UserAccount assignedEmployee = createEmployee(department);
        UserAccount otherEmployee = createEmployee(department);
        CivicIssue issue = createIssue(citizen);
        issue.assignTo(assignedEmployee);
        issues.saveAndFlush(issue);
        MockMultipartFile file = new MockMultipartFile("file", "resolution.png", "image/png", PNG_HEADER);

        mockMvc.perform(multipart("/api/v1/issues/{issueId}/attachments", issue.getId())
                        .file(file).with(jwt().jwt(token -> token.subject(otherEmployee.getEmail()))
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsFilesThatDoNotContainAnAllowedImageSignature() throws Exception {
        UserAccount citizen = createUser();
        CivicIssue issue = createIssue(citizen);
        MockMultipartFile file = new MockMultipartFile("file", "fake.png", "image/png",
                "not really an image".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/v1/issues/{issueId}/attachments", issue.getId())
                        .file(file).with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anotherCitizenCannotReadOrUploadIssueAttachments() throws Exception {
        UserAccount owner = createUser();
        UserAccount other = createUser();
        CivicIssue issue = createIssue(owner);
        MockMultipartFile file = new MockMultipartFile("file", "proof.png", "image/png", PNG_HEADER);

        mockMvc.perform(multipart("/api/v1/issues/{issueId}/attachments", issue.getId())
                        .file(file).with(jwt().jwt(token -> token.subject(other.getEmail()))))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/issues/{issueId}/attachments", issue.getId())
                        .with(jwt().jwt(token -> token.subject(other.getEmail()))))
                .andExpect(status().isNotFound());
    }

    @Test
    void issueOwnerCanBrowseAttachmentMetadataAcrossPages() throws Exception {
        UserAccount citizen = createUser();
        CivicIssue issue = createIssue(citizen);
        for (int index = 1; index <= 3; index++) {
            MockMultipartFile file = new MockMultipartFile("file", "evidence-" + index + ".png",
                    "image/png", PNG_HEADER);
            mockMvc.perform(multipart("/api/v1/issues/{issueId}/attachments", issue.getId())
                            .file(file).with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get("/api/v1/issues/{issueId}/attachments/page?page=0&size=2", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/api/v1/issues/{issueId}/attachments/page?page=1&size=2", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void attachmentMetadataPaginationRejectsInvalidBounds() throws Exception {
        UserAccount citizen = createUser();
        CivicIssue issue = createIssue(citizen);
        mockMvc.perform(get("/api/v1/issues/{issueId}/attachments/page?page=-1", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/issues/{issueId}/attachments/page?size=101", issue.getId())
                        .with(jwt().jwt(token -> token.subject(citizen.getEmail()))))
                .andExpect(status().isBadRequest());
    }

    @AfterEach
    void removeTestFiles() throws IOException {
        if (Files.exists(STORAGE)) {
            try (var paths = Files.walk(STORAGE)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private Department createDepartment() {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000_000L);
        return departments.saveAndFlush(new Department("Attachment Dept " + suffix, "AT" + suffix,
                "Department for attachment tests."));
    }

    private UserAccount createEmployee(Department department) {
        String email = "attachment-employee-" + java.util.UUID.randomUUID() + "@example.test";
        UserAccount employee = new UserAccount("Attachment Employee", email,
                encoder.encode("Strong-Password-123!"), UserRole.EMPLOYEE);
        employee.assignDepartment(department);
        return users.saveAndFlush(employee);
    }

    private UserAccount createUser() {
        String email = "attachment-" + java.util.UUID.randomUUID() + "@example.test";
        return users.saveAndFlush(new UserAccount("Attachment Citizen", email,
                encoder.encode("Strong-Password-123!"), UserRole.CITIZEN));
    }
    private CivicIssue createIssue(UserAccount citizen) {
        IssueCategory category = categories.findAllByActiveTrueOrderBySortOrderAscNameAsc().get(0);
        return issues.saveAndFlush(new CivicIssue("Attachment test issue", "Issue for attachment tests.", category, citizen));
    }
}
