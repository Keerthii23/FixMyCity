package com.fixmycity.audit;

import com.fixmycity.audit.dto.AuditEventResponse;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AuditEventCsvExporter {
    private static final String HEADER = "id,actorId,actorRole,action,resourceType,resourceId,summary,requestId,occurredAt";

    public String export(List<AuditEventResponse> events) {
        StringBuilder csv = new StringBuilder(HEADER).append("\r\n");
        for (AuditEventResponse event : events) {
            csv.append(row(event)).append("\r\n");
        }
        return csv.toString();
    }

    private String row(AuditEventResponse event) {
        return String.join(",",
                cell(event.id()), cell(event.actorId()), cell(event.actorRole()), cell(event.action()),
                cell(event.resourceType()), cell(event.resourceId()), cell(event.summary()),
                cell(event.requestId()), cell(event.occurredAt()));
    }

    private String cell(Object value) {
        String text = value == null ? "" : value.toString();
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
