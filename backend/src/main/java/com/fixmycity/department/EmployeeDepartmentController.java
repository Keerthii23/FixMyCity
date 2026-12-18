package com.fixmycity.department;

import com.fixmycity.department.dto.AssignEmployeeDepartmentRequest;
import com.fixmycity.department.dto.EmployeeAssignmentResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/employees")
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
public class EmployeeDepartmentController {
    private final EmployeeDepartmentService employeeDepartmentService;
    public EmployeeDepartmentController(EmployeeDepartmentService employeeDepartmentService) {
        this.employeeDepartmentService = employeeDepartmentService;
    }
    @PatchMapping("/{employeeId}/department")
    public EmployeeAssignmentResponse assignDepartment(@PathVariable Long employeeId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AssignEmployeeDepartmentRequest request) {
        return employeeDepartmentService.assignDepartment(employeeId, request.departmentId(), jwt.getSubject());
    }
}
