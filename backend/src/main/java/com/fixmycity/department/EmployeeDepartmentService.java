package com.fixmycity.department;

import com.fixmycity.audit.AuditEventService;
import com.fixmycity.common.exception.ResourceNotFoundException;
import com.fixmycity.department.dto.EmployeeAssignmentResponse;
import com.fixmycity.user.UserAccount;
import com.fixmycity.user.UserAccountRepository;
import com.fixmycity.user.UserRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EmployeeDepartmentService {
    private final UserAccountRepository userAccountRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditEventService auditEventService;

    public EmployeeDepartmentService(UserAccountRepository userAccountRepository,
                                     DepartmentRepository departmentRepository,
                                     AuditEventService auditEventService) {
        this.userAccountRepository = userAccountRepository;
        this.departmentRepository = departmentRepository;
        this.auditEventService = auditEventService;
    }

    public EmployeeAssignmentResponse assignDepartment(Long employeeId, Long departmentId, String actorEmail) {
        UserAccount actor = userAccountRepository.findByEmailIgnoreCase(actorEmail)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ResourceNotFoundException("The authenticated user account was not found."));
        UserAccount employee = userAccountRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("The requested employee was not found."));
        if (employee.getRole() != UserRole.EMPLOYEE) {
            throw new DepartmentAssignmentException("Only employee accounts can be assigned to a department.");
        }
        Department department = departmentRepository.findById(departmentId)
                .filter(Department::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("The requested active department was not found."));

        if (employee.getDepartment() == null || !employee.getDepartment().getId().equals(department.getId())) {
            employee.assignDepartment(department);
            userAccountRepository.saveAndFlush(employee);
            auditEventService.recordEmployeeAssignedToDepartment(employee, department, actor);
        }
        return new EmployeeAssignmentResponse(employee.getId(), employee.getFullName(), employee.getEmail(),
                department.getId(), department.getName(), department.getCode(), employee.getUpdatedAt());
    }
}
