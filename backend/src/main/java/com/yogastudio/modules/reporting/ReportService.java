package com.yogastudio.modules.reporting;

import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.leads.Lead;
import com.yogastudio.modules.leads.LeadRepository;
import com.yogastudio.modules.lms.CourseEnrollment;
import com.yogastudio.modules.lms.CourseEnrollmentRepository;
import com.yogastudio.modules.lms.CourseOrder;
import com.yogastudio.modules.lms.CourseOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final LeadRepository leadRepository;
    private final UserRepository userRepository;
    private final CourseOrderRepository orderRepository;
    private final CourseEnrollmentRepository enrollmentRepository;

    public ReportService(LeadRepository leadRepository,
                         UserRepository userRepository,
                         CourseOrderRepository orderRepository,
                         CourseEnrollmentRepository enrollmentRepository) {
        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    /**
     * SRS 1.3.26 & 2.18:
     * - Thống kê Lead (theo loại, trạng thái, nguồn), Học viên, Đơn hàng, Khóa học bán chạy, Tiến độ học tập.
     * - Business Rule 2.18: Doanh thu CHỈ tính từ giao dịch đã xác nhận (PAID/COMPLETED);
     *   đơn hủy (CANCELLED) và hoàn tiền (REFUNDED) PHẢI tách riêng hoàn toàn!
     */
    @Transactional(readOnly = true)
    public Map<String, Object> buildSummaryReport(LocalDate fromDate, LocalDate toDate) {
        List<Lead> leads = leadRepository.findAll().stream()
                .filter(l -> fromDate == null || !l.getCreatedAt().toLocalDate().isBefore(fromDate))
                .filter(l -> toDate == null || !l.getCreatedAt().toLocalDate().isAfter(toDate))
                .toList();

        List<CourseOrder> orders = orderRepository.findAll().stream()
                .filter(o -> fromDate == null || !o.getCreatedAt().toLocalDate().isBefore(fromDate))
                .filter(o -> toDate == null || !o.getCreatedAt().toLocalDate().isAfter(toDate))
                .toList();

        List<CourseEnrollment> enrollments = enrollmentRepository.findAll();

        List<CourseOrder> confirmedOrders = orders.stream()
                .filter(o -> List.of("PAID", "COMPLETED").contains(o.getStatus().toUpperCase()))
                .toList();
        List<CourseOrder> cancelledOrders = orders.stream()
                .filter(o -> "CANCELLED".equalsIgnoreCase(o.getStatus()))
                .toList();
        List<CourseOrder> refundedOrders = orders.stream()
                .filter(o -> "REFUNDED".equalsIgnoreCase(o.getStatus()))
                .toList();
        List<CourseOrder> pendingOrders = orders.stream()
                .filter(o -> List.of("PENDING", "AWAITING_VERIFICATION").contains(o.getStatus().toUpperCase()))
                .toList();

        BigDecimal confirmedRevenue = confirmedOrders.stream()
                .map(CourseOrder::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cancelledAmount = cancelledOrders.stream()
                .map(CourseOrder::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refundedAmount = refundedOrders.stream()
                .map(CourseOrder::getFinalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Long> leadsByType = leads.stream()
                .collect(Collectors.groupingBy(Lead::getLeadType, Collectors.counting()));
        Map<String, Long> leadsByStatus = leads.stream()
                .collect(Collectors.groupingBy(Lead::getStatus, Collectors.counting()));
        Map<String, Long> leadsBySource = leads.stream()
                .collect(Collectors.groupingBy(Lead::getSource, Collectors.counting()));

        List<Map<String, Object>> topCourses = confirmedOrders.stream()
                .collect(Collectors.groupingBy(CourseOrder::getCourseTitleSnapshot))
                .entrySet().stream()
                .map(e -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("courseTitle", e.getKey());
                    row.put("confirmedOrders", e.getValue().size());
                    row.put("confirmedRevenue", e.getValue().stream()
                            .map(CourseOrder::getFinalAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
                    return row;
                })
                .sorted((a, b) -> Long.compare(((Number) b.get("confirmedOrders")).longValue(),
                        ((Number) a.get("confirmedOrders")).longValue()))
                .toList();

        double avgProgress = enrollments.isEmpty() ? 0.0 :
                Math.round(enrollments.stream().mapToInt(CourseEnrollment::getProgressPercent).average().orElse(0.0) * 10.0) / 10.0;

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("totalStudents", userRepository.findByRoleCode("STUDENT").size());
        report.put("totalLeads", leads.size());
        report.put("leadsByType", leadsByType);
        report.put("leadsByStatus", leadsByStatus);
        report.put("leadsBySource", leadsBySource);

        report.put("ordersSummary", Map.of(
                "totalOrders", orders.size(),
                "confirmedOrdersCount", confirmedOrders.size(),
                "pendingOrdersCount", pendingOrders.size(),
                "cancelledOrdersCount", cancelledOrders.size(),
                "refundedOrdersCount", refundedOrders.size()
        ));

        // Tách riêng hoàn toàn doanh thu đã xác nhận và đơn hủy / hoàn tiền (SRS 2.18)
        report.put("financialSummary", Map.of(
                "confirmedRevenue", confirmedRevenue,
                "cancelledOrdersAmount", cancelledAmount,
                "refundedOrdersAmount", refundedAmount
        ));

        report.put("learningSummary", Map.of(
                "totalEnrollments", enrollments.size(),
                "activeEnrollments", enrollments.stream().filter(e -> "ACTIVE".equalsIgnoreCase(e.getStatus())).count(),
                "revokedEnrollments", enrollments.stream().filter(e -> "REVOKED".equalsIgnoreCase(e.getStatus())).count(),
                "averageProgressPercent", avgProgress
        ));

        report.put("topSellingCourses", topCourses);
        return report;
    }
}
