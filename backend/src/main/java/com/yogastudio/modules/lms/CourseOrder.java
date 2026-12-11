package com.yogastudio.modules.lms;

import com.yogastudio.modules.auth.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class CourseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_code", nullable = false, unique = true, length = 50)
    private String orderCode;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "course_id", nullable = false)
    private OnlineCourse course;

    @Column(name = "course_title_snapshot", nullable = false, length = 200)
    private String courseTitleSnapshot;

    @Column(name = "original_price_snapshot", nullable = false, precision = 12, scale = 2)
    private BigDecimal originalPriceSnapshot;

    @Column(name = "effective_price_snapshot", nullable = false, precision = 12, scale = 2)
    private BigDecimal effectivePriceSnapshot;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "final_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal finalAmount;

    @Column(name = "promotion_code", length = 40)
    private String promotionCode;

    @Column(name = "payment_method", length = 30)
    private String paymentMethod;

    @Column(nullable = false, length = 30)
    private String status = "PENDING"; // PENDING, AWAITING_VERIFICATION, PAID, COMPLETED, FAILED, CANCELLED, REFUNDED

    @Column(length = 400)
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() { this.updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public OnlineCourse getCourse() { return course; }
    public void setCourse(OnlineCourse course) { this.course = course; }
    public String getCourseTitleSnapshot() { return courseTitleSnapshot; }
    public void setCourseTitleSnapshot(String courseTitleSnapshot) { this.courseTitleSnapshot = courseTitleSnapshot; }
    public BigDecimal getOriginalPriceSnapshot() { return originalPriceSnapshot; }
    public void setOriginalPriceSnapshot(BigDecimal originalPriceSnapshot) { this.originalPriceSnapshot = originalPriceSnapshot; }
    public BigDecimal getEffectivePriceSnapshot() { return effectivePriceSnapshot; }
    public void setEffectivePriceSnapshot(BigDecimal effectivePriceSnapshot) { this.effectivePriceSnapshot = effectivePriceSnapshot; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }
    public BigDecimal getFinalAmount() { return finalAmount; }
    public void setFinalAmount(BigDecimal finalAmount) { this.finalAmount = finalAmount; }
    public String getPromotionCode() { return promotionCode; }
    public void setPromotionCode(String promotionCode) { this.promotionCode = promotionCode; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
