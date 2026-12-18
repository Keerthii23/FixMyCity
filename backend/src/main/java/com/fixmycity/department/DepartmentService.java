package com.fixmycity.department;

import com.fixmycity.audit.AuditEventService;
import com.fixmycity.common.exception.DuplicateResourceException;
import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.department.dto.CreateDepartmentRequest;
import com.fixmycity.department.dto.DepartmentResponse;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class DepartmentService {
    private final DepartmentRepository departmentRepository;
    private final UserAccountRepository userAccountRepository;
    private final AuditEventService auditEventService;

    public DepartmentService(DepartmentRepository departmentRepository,
                             UserAccountRepository userAccountRepository,
                             AuditEventService auditEventService) {
        this.departmentRepository = departmentRepository;
        this.userAccountRepository = userAccountRepository;
        this.auditEventService = auditEventService;
    }

    public DepartmentResponse createDepartment(String actorEmail, CreateDepartmentRequest request) {
        String name = request.name().trim();
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        String description = request.description().trim();
        if (departmentRepository.existsByNameIgnoreCaseOrCodeIgnoreCase(name, code)) {
            throw new DuplicateResourceException("A department with this name or code already exists.");
        }
        UserAccount actor = userAccountRepository.findByEmailIgnoreCase(actorEmail)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
        Department department = departmentRepository.saveAndFlush(new Department(name, code, description));
        auditEventService.recordDepartmentCreated(department, actor);
        return toResponse(department);
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> getDepartments() {
        return departmentRepository.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    private DepartmentResponse toResponse(Department department) {
        return new DepartmentResponse(department.getId(), department.getName(), department.getCode(),
                department.getDescription(), department.isActive(), department.getCreatedAt());
    }
}
