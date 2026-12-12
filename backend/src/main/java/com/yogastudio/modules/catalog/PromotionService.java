package com.yogastudio.modules.catalog;

import com.yogastudio.common.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
public class PromotionService {

    private final PromotionRepository promotionRepository;

    public PromotionService(PromotionRepository promotionRepository) {
        this.promotionRepository = promotionRepository;
    }

    public record DiscountResult(String code, BigDecimal originalAmount, BigDecimal discountAmount,
            BigDecimal finalAmount) {
    }

    @Transactional(readOnly = true)
    public List<Promotion> listActive() {
        LocalDate today = LocalDate.now();
        return promotionRepository.findByActiveTrueAndValidFromLessThanEqualAndValidUntilGreaterThanEqual(today, today);
    }

    @Transactional(readOnly = true)
    public DiscountResult previewDiscount(String promoCode, BigDecimal amount, Long courseId) {
        if (promoCode == null || promoCode.isBlank()) {
            return new DiscountResult(null, amount, BigDecimal.ZERO, amount);
        }
        Promotion p = validateAndGet(promoCode, amount, courseId);
        BigDecimal discount = computeDiscount(p, amount);
        return new DiscountResult(p.getCode(), amount, discount, amount.subtract(discount).max(BigDecimal.ZERO));
    }

    @Transactional
    public DiscountResult applyPromotion(String promoCode, BigDecimal amount, Long courseId) {
        if (promoCode == null || promoCode.isBlank()) {
            return new DiscountResult(null, amount, BigDecimal.ZERO, amount);
        }
        Promotion p = validateAndGet(promoCode, amount, courseId);
        BigDecimal discount = computeDiscount(p, amount);
        p.setUsedCount((p.getUsedCount() == null ? 0 : p.getUsedCount()) + 1);
        promotionRepository.save(p);
        return new DiscountResult(p.getCode(), amount, discount, amount.subtract(discount).max(BigDecimal.ZERO));
    }

    private Promotion validateAndGet(String promoCode, BigDecimal amount, Long courseId) {
        Promotion p = promotionRepository.findByCodeIgnoreCase(promoCode.trim())
                .orElseThrow(() -> new BusinessException("Mã ưu đãi không tồn tại"));
        LocalDate today = LocalDate.now();
        if (!Boolean.TRUE.equals(p.getActive()) || today.isBefore(p.getValidFrom())
                || today.isAfter(p.getValidUntil())) {
            throw new BusinessException("Mã ưu đãi đã hết hạn hoặc tạm ngưng");
        }
        if (p.getMaxUses() != null && p.getUsedCount() >= p.getMaxUses()) {
            throw new BusinessException("Mã ưu đãi đã hết lượt sử dụng");
        }
        if (p.getMinOrderAmount() != null && amount.compareTo(p.getMinOrderAmount()) < 0) {
            throw new BusinessException("Đơn hàng chưa đạt giá trị tối thiểu để áp dụng mã ưu đãi");
        }
        if (p.getApplicableCourseId() != null && courseId != null
                && !Objects.equals(p.getApplicableCourseId(), courseId)) {
            throw new BusinessException("Mã ưu đãi này chỉ áp dụng cho khóa học được chỉ định");
        }
        return p;
    }

    private BigDecimal computeDiscount(Promotion p, BigDecimal amount) {
        if ("PERCENT".equalsIgnoreCase(p.getDiscountType())) {
            return amount.multiply(p.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                    .min(amount);
        }
        return p.getDiscountValue().min(amount);
    }
}
