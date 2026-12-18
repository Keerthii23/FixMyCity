package com.fixmycity.issue.dto;

import java.math.BigDecimal;

public record IssueLocationResponse(
        BigDecimal latitude,
        BigDecimal longitude,
        String address,
        String landmark
) {
}
