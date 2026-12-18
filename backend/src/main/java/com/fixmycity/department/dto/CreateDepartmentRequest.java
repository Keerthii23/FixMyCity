package com.fixmycity.department.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateDepartmentRequest(
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9_-]{1,19}",
                message = "Code must contain 2 to 20 letters, numbers, underscores, or hyphens.") String code,
        @NotBlank @Size(max = 500) String description
) { }
