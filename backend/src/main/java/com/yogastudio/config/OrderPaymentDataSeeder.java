package com.yogastudio.config;

import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import com.yogastudio.modules.lms.*;
import com.yogastudio.modules.payments.Payment;
import com.yogastudio.modules.payments.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
@Order(6)
public class OrderPaymentDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(OrderPaymentDataSeeder.class);

    private final AppProperties appProperties;
    private final CourseOrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final OnlineCourseRepository courseRepository;
    private final UserRepository userRepository;

    public OrderPaymentDataSeeder(AppProperties appProperties,
                                  CourseOrderRepository orderRepository,
                                  PaymentRepository paymentRepository,
                                  OnlineCourseRepository courseRepository,
                                  UserRepository userRepository) {
        this.appProperties = appProperties;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) return;
        if (orderRepository.count() > 0) return;

        User student1 = userRepository.findByEmailIgnoreCase("student@yogadaily.vn").orElse(null);
        User student2 = userRepository.findByEmailIgnoreCase("student2@yogadaily.vn").orElse(null);
        OnlineCourse c1 = courseRepository.findByCodeIgnoreCase("ONL-BASIC-01").orElse(null);
        OnlineCourse c3 = courseRepository.findByCodeIgnoreCase("ONL-SLIM-01").orElse(null);
        if (student1 == null || student2 == null || c1 == null || c3 == null) return;

        log.info("Seeding sample Orders & Payments (Online Paid, Pending Manual Bank Transfer, Cancelled) (SRS 2.11-2.13, 2.18)...");

        CourseOrder paidOrder = new CourseOrder();
        paidOrder.setOrderCode("ORD-SEED-001");
        paidOrder.setUser(student1);
        paidOrder.setCourse(c1);
        paidOrder.setCourseTitleSnapshot(c1.getTitle());
        paidOrder.setOriginalPriceSnapshot(c1.getPrice());
        paidOrder.setEffectivePriceSnapshot(c1.getEffectivePrice());
        paidOrder.setDiscountAmount(BigDecimal.ZERO);
        paidOrder.setFinalAmount(c1.getEffectivePrice());
        paidOrder.setPaymentMethod("ONLINE_GATEWAY");
        paidOrder.setStatus("COMPLETED");
        paidOrder = orderRepository.save(paidOrder);

        Payment paidPay = new Payment();
        paidPay.setOrder(paidOrder);
        paidPay.setUser(student1);
        paidPay.setAmount(paidOrder.getFinalAmount());
        paidPay.setMethod("ONLINE_GATEWAY");
        paidPay.setStatus("PAID");
        paidPay.setTransactionRef("TX-SEED-PAID-001");
        paidPay.setTransferContent(paidOrder.getOrderCode());
        paidPay.setPaidAt(LocalDateTime.now().minusDays(2));
        paymentRepository.save(paidPay);

        CourseOrder pendingOrder = new CourseOrder();
        pendingOrder.setOrderCode("ORD-SEED-002");
        pendingOrder.setUser(student2);
        pendingOrder.setCourse(c3);
        pendingOrder.setCourseTitleSnapshot(c3.getTitle());
        pendingOrder.setOriginalPriceSnapshot(c3.getPrice());
        pendingOrder.setEffectivePriceSnapshot(c3.getEffectivePrice());
        pendingOrder.setDiscountAmount(BigDecimal.ZERO);
        pendingOrder.setFinalAmount(c3.getEffectivePrice());
        pendingOrder.setPaymentMethod("BANK_TRANSFER");
        pendingOrder.setStatus("AWAITING_VERIFICATION");
        pendingOrder = orderRepository.save(pendingOrder);

        Payment pendingPay = new Payment();
        pendingPay.setOrder(pendingOrder);
        pendingPay.setUser(student2);
        pendingPay.setAmount(pendingOrder.getFinalAmount());
        pendingPay.setMethod("BANK_TRANSFER");
        pendingPay.setStatus("PENDING_VERIFICATION");
        pendingPay.setTransactionRef("TX-SEED-BANK-002");
        pendingPay.setTransferContent(pendingOrder.getOrderCode());
        pendingPay.setProofNote("Đã CK Vietcombank lúc 09:30 nội dung ORD-SEED-002");
        paymentRepository.save(pendingPay);

        CourseOrder cancelledOrder = new CourseOrder();
        cancelledOrder.setOrderCode("ORD-SEED-003");
        cancelledOrder.setUser(student2);
        cancelledOrder.setCourse(c1);
        cancelledOrder.setCourseTitleSnapshot(c1.getTitle());
        cancelledOrder.setOriginalPriceSnapshot(c1.getPrice());
        cancelledOrder.setEffectivePriceSnapshot(c1.getEffectivePrice());
        cancelledOrder.setDiscountAmount(BigDecimal.ZERO);
        cancelledOrder.setFinalAmount(c1.getEffectivePrice());
        cancelledOrder.setStatus("CANCELLED");
        cancelledOrder.setNote("Học viên đổi ý");
        orderRepository.save(cancelledOrder);
    }
}
