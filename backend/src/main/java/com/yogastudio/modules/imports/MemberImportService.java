package com.yogastudio.modules.imports;

import com.yogastudio.common.BusinessException;
import com.yogastudio.modules.audit.AuditLogService;
import com.yogastudio.modules.auth.Role;
import com.yogastudio.modules.auth.RoleRepository;
import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.lms.CourseEnrollment;
import com.yogastudio.modules.lms.CourseEnrollmentRepository;
import com.yogastudio.modules.lms.OnlineCourse;
import com.yogastudio.modules.lms.OnlineCourseRepository;
import com.yogastudio.security.AuthPrincipal;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class MemberImportService {

    private static final Pattern EMAIL_REGEX = Pattern.compile("(?i)^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$");
    private static final String[] HEADERS = {
            "fullName", "email", "phone", "courseCode", "totalSessions", "usedSessions", "expiresAt", "status"
    };

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OnlineCourseRepository courseRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public MemberImportService(UserRepository userRepository,
                               RoleRepository roleRepository,
                               OnlineCourseRepository courseRepository,
                               CourseEnrollmentRepository enrollmentRepository,
                               PasswordEncoder passwordEncoder,
                               AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    public byte[] buildCsvTemplate() {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // UTF-8 BOM for Excel Vietnamese compatibility
        sb.append(String.join(",", HEADERS)).append("\r\n");
        sb.append("Nguyễn Thị Lan,lan.nguyen@example.com,0901234567,ONL-BASIC-01,12,3,")
                .append(LocalDate.now().plusDays(30)).append(",ACTIVE\r\n");
        sb.append("Trần Minh Quân,quan.tran@example.com,0912345678,ONL-THERAPY-01,10,9,")
                .append(LocalDate.now().plusDays(5)).append(",ACTIVE\r\n");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] buildXlsxTemplate() {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("HoiVien_GoiTap");
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                headerRow.createCell(i).setCellValue(HEADERS[i]);
            }
            Object[][] samples = {
                    {"Nguyễn Thị Lan", "lan.nguyen@example.com", "0901234567", "ONL-BASIC-01", 12, 3, LocalDate.now().plusDays(30).toString(), "ACTIVE"},
                    {"Trần Minh Quân", "quan.tran@example.com", "0912345678", "ONL-THERAPY-01", 10, 9, LocalDate.now().plusDays(5).toString(), "ACTIVE"}
            };
            for (int r = 0; r < samples.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < samples[r].length; c++) {
                    Object val = samples[r][c];
                    if (val instanceof Number num) {
                        row.createCell(c).setCellValue(num.doubleValue());
                    } else {
                        row.createCell(c).setCellValue(String.valueOf(val));
                    }
                }
            }
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new BusinessException("Không thể tạo tệp mẫu Excel: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public MemberImportDtos.ImportReportResponse preview(MultipartFile file) {
        return process(null, file, false);
    }

    @Transactional
    public MemberImportDtos.ImportReportResponse commit(AuthPrincipal actor, MultipartFile file) {
        return process(actor, file, true);
    }

    private MemberImportDtos.ImportReportResponse process(AuthPrincipal actor, MultipartFile file, boolean commit) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn tệp CSV hoặc Excel (.xlsx) để nhập dữ liệu");
        }
        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "import.csv";
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        List<RawRow> rawRows;
        if (lowerName.endsWith(".xlsx")) {
            rawRows = parseXlsx(file);
        } else if (lowerName.endsWith(".csv") || lowerName.endsWith(".txt")) {
            rawRows = parseCsv(file);
        } else {
            throw new BusinessException("Định dạng tệp chưa được hỗ trợ. Vui lòng sử dụng tệp .csv hoặc .xlsx");
        }

        if (rawRows.isEmpty()) {
            throw new BusinessException("Tệp không có dòng dữ liệu nào để nhập");
        }

        Role studentRole = roleRepository.findByCodeIgnoreCase("STUDENT")
                .orElseThrow(() -> new BusinessException("Không tìm thấy vai trò STUDENT trong hệ thống"));

        List<MemberImportDtos.ImportRowResult> rowResults = new ArrayList<>();
        int validCount = 0;
        int errorCount = 0;
        int membersCreated = 0;
        int membersUpdated = 0;
        int packagesUpserted = 0;

        for (RawRow raw : rawRows) {
            List<String> errors = new ArrayList<>();
            String fullName = raw.fullName();
            String email = raw.email().toLowerCase(Locale.ROOT);
            String phone = raw.phone();
            String courseCode = raw.courseCode().toUpperCase(Locale.ROOT);
            String status = raw.status().isBlank() ? "ACTIVE" : raw.status().toUpperCase(Locale.ROOT);

            if (fullName.isBlank()) errors.add("Thiếu họ tên (fullName)");
            if (email.isBlank() || !EMAIL_REGEX.matcher(email).matches()) {
                errors.add("Email không hợp lệ (" + raw.email() + ")");
            }

            OnlineCourse course = null;
            if (!courseCode.isBlank()) {
                course = courseRepository.findByCodeIgnoreCase(courseCode).orElse(null);
                if (course == null) {
                    errors.add("Không tìm thấy mã gói/khóa học: " + courseCode);
                }
            }

            Integer totalSessions = null;
            if (!raw.totalSessions().isBlank()) {
                try {
                    totalSessions = Integer.parseInt(raw.totalSessions());
                    if (totalSessions < 0) errors.add("Tổng số buổi phải >= 0");
                } catch (NumberFormatException ex) {
                    errors.add("Tổng số buổi không phải số nguyên (" + raw.totalSessions() + ")");
                }
            }

            Integer usedSessions = 0;
            if (!raw.usedSessions().isBlank()) {
                try {
                    usedSessions = Integer.parseInt(raw.usedSessions());
                    if (usedSessions < 0) errors.add("Số buổi đã dùng phải >= 0");
                } catch (NumberFormatException ex) {
                    errors.add("Số buổi đã dùng không phải số nguyên (" + raw.usedSessions() + ")");
                }
            }
            if (totalSessions != null && usedSessions != null && usedSessions > totalSessions) {
                errors.add("Số buổi đã dùng (" + usedSessions + ") vượt quá tổng số buổi (" + totalSessions + ")");
            }

            LocalDateTime expiresAt = null;
            if (!raw.expiresAt().isBlank()) {
                try {
                    expiresAt = LocalDate.parse(raw.expiresAt()).atTime(23, 59, 59);
                } catch (DateTimeParseException ex) {
                    errors.add("Ngày hết hạn sai định dạng yyyy-MM-dd (" + raw.expiresAt() + ")");
                }
            }

            if (!List.of("ACTIVE", "EXPIRED", "REVOKED").contains(status)) {
                errors.add("Trạng thái không hợp lệ (chấp nhận ACTIVE / EXPIRED / REVOKED)");
            }

            if (!errors.isEmpty()) {
                errorCount++;
                rowResults.add(new MemberImportDtos.ImportRowResult(
                        raw.rowNumber(), fullName, email, phone, courseCode,
                        totalSessions, usedSessions, raw.expiresAt(), status,
                        false, "ERROR", errors
                ));
                continue;
            }

            validCount++;
            Optional<User> existingUserOpt = userRepository.findByEmailIgnoreCase(email);
            String action = existingUserOpt.isPresent() ? "UPDATE" : "CREATE";

            if (commit) {
                User member;
                if (existingUserOpt.isPresent()) {
                    member = existingUserOpt.get();
                    member.setFullName(fullName);
                    if (!phone.isBlank()) member.setPhone(phone);
                    member = userRepository.save(member);
                    membersUpdated++;
                } else {
                    member = new User();
                    member.setFullName(fullName);
                    member.setEmail(email);
                    member.setPhone(phone.isBlank() ? null : phone);
                    member.setPasswordHash(passwordEncoder.encode("Yoga@123"));
                    member.setRole(studentRole);
                    member.setStatus("ACTIVE");
                    member = userRepository.save(member);
                    membersCreated++;
                }

                if (course != null) {
                    CourseEnrollment enrollment = enrollmentRepository
                            .findByUserIdAndCourseId(member.getId(), course.getId())
                            .orElseGet(CourseEnrollment::new);
                    enrollment.setUser(member);
                    enrollment.setCourse(course);
                    if (enrollment.getGrantSource() == null || enrollment.getGrantSource().isBlank()) {
                        enrollment.setGrantSource("IMPORT");
                    }
                    enrollment.setStatus(status);
                    enrollment.setTotalSessions(totalSessions);
                    enrollment.setUsedSessions(usedSessions != null ? usedSessions : 0);
                    enrollment.setExpiresAt(expiresAt);
                    if (totalSessions != null && totalSessions > 0 && usedSessions != null) {
                        enrollment.setProgressPercent(Math.min(100, (usedSessions * 100) / totalSessions));
                    }
                    enrollmentRepository.save(enrollment);
                    packagesUpserted++;
                }
            }

            rowResults.add(new MemberImportDtos.ImportRowResult(
                    raw.rowNumber(), fullName, email, phone, courseCode,
                    totalSessions, usedSessions, raw.expiresAt(), status,
                    true, action, List.of()
            ));
        }

        if (commit && actor != null) {
            auditLogService.record(actor, "IMPORT_MEMBERS_PACKAGES", "USER_IMPORT", null,
                    "Nhập tệp " + fileName + ": hợp lệ " + validCount + "/" + rawRows.size()
                            + ", tạo mới " + membersCreated + ", cập nhật " + membersUpdated + ", gói tập " + packagesUpserted);
        }

        return new MemberImportDtos.ImportReportResponse(
                fileName, commit, rawRows.size(), validCount, errorCount,
                membersCreated, membersUpdated, packagesUpserted, rowResults
        );
    }

    private List<RawRow> parseCsv(MultipartFile file) {
        List<RawRow> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) return rows;
            headerLine = stripBom(headerLine);
            Map<String, Integer> colMap = buildColumnMap(splitCsvLine(headerLine));

            String line;
            int rowNum = 1;
            while ((line = reader.readLine()) != null) {
                rowNum++;
                if (line.trim().isEmpty()) continue;
                List<String> cells = splitCsvLine(line);
                rows.add(toRawRow(rowNum, cells, colMap));
            }
            return rows;
        } catch (IOException ex) {
            throw new BusinessException("Không thể đọc tệp CSV: " + ex.getMessage());
        }
    }

    private List<RawRow> parseXlsx(MultipartFile file) {
        List<RawRow> rows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (InputStream in = file.getInputStream(); Workbook wb = new XSSFWorkbook(in)) {
            Sheet sheet = wb.getSheetAt(0);
            if (sheet == null || sheet.getPhysicalNumberOfRows() == 0) return rows;
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) return rows;

            List<String> headerCells = new ArrayList<>();
            int maxCols = Math.max(HEADERS.length, headerRow.getLastCellNum());
            for (int c = 0; c < maxCols; c++) {
                Cell cell = headerRow.getCell(c);
                headerCells.add(cell == null ? "" : stripBom(formatter.formatCellValue(cell)).trim());
            }
            Map<String, Integer> colMap = buildColumnMap(headerCells);

            for (int r = sheet.getFirstRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                List<String> cells = new ArrayList<>();
                boolean hasAny = false;
                for (int c = 0; c < maxCols; c++) {
                    Cell cell = row.getCell(c);
                    String val = cell == null ? "" : formatter.formatCellValue(cell).trim();
                    if (!val.isBlank()) hasAny = true;
                    cells.add(val);
                }
                if (!hasAny) continue;
                rows.add(toRawRow(r + 1, cells, colMap));
            }
            return rows;
        } catch (Exception ex) {
            throw new BusinessException("Không thể đọc tệp Excel (.xlsx): " + ex.getMessage());
        }
    }

    private Map<String, Integer> buildColumnMap(List<String> headerCells) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < headerCells.size(); i++) {
            String key = headerCells.get(i).trim().toLowerCase(Locale.ROOT).replaceAll("[\\s_-]", "");
            map.put(key, i);
        }
        return map;
    }

    private RawRow toRawRow(int rowNum, List<String> cells, Map<String, Integer> colMap) {
        return new RawRow(
                rowNum,
                cell(cells, colMap, 0, "fullname", "hoten", "name"),
                cell(cells, colMap, 1, "email"),
                cell(cells, colMap, 2, "phone", "sdt", "sodienthoai"),
                cell(cells, colMap, 3, "coursecode", "packagecode", "magoi", "makhoahoc"),
                cell(cells, colMap, 4, "totalsessions", "tongsobuoi", "tongbuoi"),
                cell(cells, colMap, 5, "usedsessions", "sobuoidadung", "dadung"),
                cell(cells, colMap, 6, "expiresat", "ngayhethan", "handung"),
                cell(cells, colMap, 7, "status", "trangthai")
        );
    }

    private String cell(List<String> cells, Map<String, Integer> colMap, int fallbackIdx, String... aliases) {
        Integer idx = null;
        for (String a : aliases) {
            if (colMap.containsKey(a)) {
                idx = colMap.get(a);
                break;
            }
        }
        if (idx == null) idx = fallbackIdx;
        if (idx < 0 || idx >= cells.size()) return "";
        return cells.get(idx) == null ? "" : cells.get(idx).trim();
    }

    private List<String> splitCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                out.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        out.add(cur.toString().trim());
        return out;
    }

    private String stripBom(String s) {
        return (s != null && s.startsWith("\uFEFF")) ? s.substring(1) : (s == null ? "" : s);
    }

    private record RawRow(
            int rowNumber,
            String fullName,
            String email,
            String phone,
            String courseCode,
            String totalSessions,
            String usedSessions,
            String expiresAt,
            String status
    ) {}
}
