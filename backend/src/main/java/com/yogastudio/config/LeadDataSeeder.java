package com.yogastudio.config;

import com.yogastudio.modules.leads.Lead;
import com.yogastudio.modules.leads.LeadRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(4)
public class LeadDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(LeadDataSeeder.class);

    private final AppProperties appProperties;
    private final LeadRepository leadRepository;

    public LeadDataSeeder(AppProperties appProperties, LeadRepository leadRepository) {
        this.appProperties = appProperties;
        this.leadRepository = leadRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) return;
        if (leadRepository.count() > 0) return;

        log.info("Seeding sample Leads (Consultation, 7-Day Free Course, Contact) (SRS 2.4, 2.5, 2.7)...");

        Lead l1 = new Lead();
        l1.setLeadType("CONSULTATION");
        l1.setFullName("Nguyễn Thảo Vy");
        l1.setEmail("thaovy@example.com");
        l1.setPhone("0912345678");
        l1.setInterest("Yoga Trị liệu Cổ Vai Gáy");
        l1.setSource("WEBSITE_CONSULTATION");
        l1.setStatus("NEW");
        leadRepository.save(l1);

        Lead l2 = new Lead();
        l2.setLeadType("FREE_7_DAYS");
        l2.setFullName("Đỗ Minh Quân");
        l2.setEmail("minhquan@example.com");
        l2.setPhone("0988777666");
        l2.setInterest("Chương trình 7 ngày trẻ, khỏe, đẹp cùng Yoga");
        l2.setSource("FREE_7_DAYS_LANDING");
        l2.setStatus("CONTACTED");
        l2.setDeliveryStatus("SENT");
        leadRepository.save(l2);

        Lead l3 = new Lead();
        l3.setLeadType("CONTACT");
        l3.setFullName("Phạm Quỳnh Anh");
        l3.setEmail("quynhanh@example.com");
        l3.setPhone("0903112233");
        l3.setInterest("Hỏi về lớp Yoga Doanh nghiệp");
        l3.setMessage("Công ty mình có 25 nhân sự muốn tổ chức lớp Yoga chiều thứ 6 hàng tuần.");
        l3.setSource("CONTACT_PAGE");
        l3.setStatus("NEW");
        leadRepository.save(l3);
    }
}
