package com.fixmycity.audit;

import com.fixmycity.audit.dto.AuditEventResponse;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class AuditEventCsvExporterTest {
    private final AuditEventCsvExporter exporter = new AuditEventCsvExporter();

    @Test
    void exportsHeadersEscapedValuesAndProtectsSpreadsheetFormulaCells() {
        AuditEventResponse event = new AuditEventResponse(12L, 7L, "SYSTEM_ADMIN",
                AuditAction.ISSUE_CREATED, "CIVIC_ISSUE", 88L,
                "=HYPERLINK(\"https://example.test\",\"open\")",
                "request,with,commas", Instant.parse("2026-12-18T10:15:30Z"));

        String csv = exporter.export(List.of(event));

        assertThat(csv).startsWith("id,actorId,actorRole,action,resourceType,resourceId,summary,requestId,occurredAt\r\n");
        assertThat(csv).contains("\"'=HYPERLINK(\"\"https://example.test\"\",\"\"open\"\")\"");
        assertThat(csv).contains("\"request,with,commas\"");
        assertThat(csv).endsWith("\"2026-12-18T10:15:30Z\"\r\n");
    }

    @Test
    void exportsEmptyResultsWithHeaderAndBlankNullableCells() {
        String csv = exporter.export(List.of());
        assertThat(csv).isEqualTo("id,actorId,actorRole,action,resourceType,resourceId,summary,requestId,occurredAt\r\n");
    }
}
