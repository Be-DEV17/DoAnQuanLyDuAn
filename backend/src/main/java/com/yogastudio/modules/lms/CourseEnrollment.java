package com.yogastudio.modules.lms;

import com.yogastudio.modules.auth.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "course_enrollments", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "course_id"}))
public class CourseEnrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "course_id", nullable = false)
    private OnlineCourse course;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "activation_code_id")
    private Long activationCodeId;

    @Column(name = "grant_source", nullable = false, length = 30)
    private String grantSource; // ONLINE_PAYMENT, MANUAL_APPROVAL, ACTIVATION_CODE, ADMIN_GRANT

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE"; // ACTIVE, EXPIRED, REVOKED

    @Column(name = "granted_at", nullable = false)
    private LocalDateTime grantedAt = LocalDateTime.now();

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "revoked_reason", length = 300)
    private String revokedReason;

    @Column(name = "progress_percent", nullable = false)
    private Integer progressPercent = 0;

    @Column(name = "total_sessions")
    private Integer totalSessions;

    @Column(name = "used_sessions", nullable = false)
    private Integer usedSessions = 0;

    public Integer getRemainingSessions() {
        if (totalSessions == null) return null;
        return Math.max(0, totalSessions - (usedSessions == null ? 0 : usedSessions));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public OnlineCourse getCourse() { return course; }
    public void setCourse(OnlineCourse course) { this.course = course; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getActivationCodeId() { return activationCodeId; }
    public void setActivationCodeId(Long activationCodeId) { this.activationCodeId = activationCodeId; }
    public String getGrantSource() { return grantSource; }
    public void setGrantSource(String grantSource) { this.grantSource = grantSource; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getGrantedAt() { return grantedAt; }
    public void setGrantedAt(LocalDateTime grantedAt) { this.grantedAt = grantedAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public String getRevokedReason() { return revokedReason; }
    public void setRevokedReason(String revokedReason) { this.revokedReason = revokedReason; }
    public Integer getProgressPercent() { return progressPercent; }
    public void setProgressPercent(Integer progressPercent) { this.progressPercent = progressPercent; }
    public Integer getTotalSessions() { return totalSessions; }
    public void setTotalSessions(Integer totalSessions) { this.totalSessions = totalSessions; }
    public Integer getUsedSessions() { return usedSessions; }
    public void setUsedSessions(Integer usedSessions) { this.usedSessions = usedSessions; }
}
