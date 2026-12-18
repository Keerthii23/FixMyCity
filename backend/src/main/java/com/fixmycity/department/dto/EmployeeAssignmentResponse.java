package com.fixmycity.department.dto;

import java.time.Instant;

public record EmployeeAssignmentResponse(Long employeeId, String employeeName, String employeeEmail,
                                          Long departmentId, String departmentName, String departmentCode,
                                          Instant updatedAt) { }
