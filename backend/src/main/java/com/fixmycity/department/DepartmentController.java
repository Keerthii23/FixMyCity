package com.fixmycity.department;

import com.fixmycity.department.dto.CreateDepartmentRequest;
import com.fixmycity.department.dto.DepartmentResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/departments")
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
public class DepartmentController {
    private final DepartmentService departmentService;
    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }
    @GetMapping
    public List<DepartmentResponse> getDepartments() {
        return departmentService.getDepartments();
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentResponse createDepartment(@AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody CreateDepartmentRequest request) {
        return departmentService.createDepartment(jwt.getSubject(), request);
    }
}
