package com.yogastudio.modules.imports;

import java.util.List;

public class MemberImportDtos {

    public record ImportRowResult(
            int rowNumber,
            String fullName,
            String email,
            String phone,
            String courseCode,
            Integer totalSessions,
            Integer usedSessions,
            String expiresAt,
            String status,
            boolean valid,
            String action, // CREATE, UPDATE, ERROR
            List<String> errors
    ) {}

    public record ImportReportResponse(
            String fileName,
            boolean committed,
            int totalRows,
            int validRows,
            int errorRows,
            int membersCreated,
            int membersUpdated,
            int packagesUpserted,
            List<ImportRowResult> rows
    ) {}
}
