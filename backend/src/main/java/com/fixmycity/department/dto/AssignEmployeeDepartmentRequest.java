package com.fixmycity.department.dto;

import jakarta.validation.constraints.NotNull;

public record AssignEmployeeDepartmentRequest(@NotNull Long departmentId) { }
