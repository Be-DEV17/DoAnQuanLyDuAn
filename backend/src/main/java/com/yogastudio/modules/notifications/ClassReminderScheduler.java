package com.yogastudio.modules.notifications;

import com.yogastudio.modules.catalog.ClassRegistration;
import com.yogastudio.modules.catalog.ClassRegistrationRepository;
import com.yogastudio.modules.catalog.ClassSchedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClassReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(ClassReminderScheduler.class);

    private final ClassRegistrationRepository registrationRepository;
    private final EmailService emailService;
    private final NotificationService notificationService;
    private final boolean reminderEnabled;
    private final int hoursBefore;

    public ClassReminderScheduler(ClassRegistrationRepository registrationRepository,
                                  EmailService emailService,
                                  NotificationService notificationService,
                                  @Value("${app.reminder.enabled:true}") boolean reminderEnabled,
                                  @Value("${app.reminder.hours-before:24}") int hoursBefore) {
        this.registrationRepository = registrationRepository;
        this.emailService = emailService;
        this.notificationService = notificationService;
        this.reminderEnabled = reminderEnabled;
        this.hoursBefore = hoursBefore;
    }

    @Scheduled(fixedDelayString = "${app.reminder.poll-ms:300000}")
    @Transactional
    public void scheduledReminderDispatch() {
        if (!reminderEnabled) {
            return;
        }
        int sent = dispatchUpcomingClassReminders(hoursBefore);
        if (sent > 0) {
            log.info("Đã gửi {} thông báo nhắc lịch tập sắp diễn ra", sent);
        }
    }

    @Transactional
    public int dispatchUpcomingClassReminders(int hoursAhead) {
        int windowHours = Math.max(1, hoursAhead);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime upperBound = now.plusHours(windowHours);

        List<ClassRegistration> pending = registrationRepository.findByStatusAndReminderSentAtIsNull("REGISTERED");
        int count = 0;
        for (ClassRegistration reg : pending) {
            ClassSchedule s = reg.getSchedule();
            if (s == null || "CANCELLED".equalsIgnoreCase(s.getStatus()) || "EXPIRED".equalsIgnoreCase(s.getStatus())) {
                continue;
            }
            LocalDateTime classStart = LocalDateTime.of(s.getScheduleDate(), s.getStartTime());
            if (classStart.isBefore(now) || classStart.isAfter(upperBound)) {
                continue;
            }
            String instructor = s.getInstructor() != null ? s.getInstructor().getFullName() : "HLV ZenflowYOGA";
            String subject = "[ZenflowYOGA] Nhắc lịch tập sắp diễn ra: " + s.getYogaClass().getName();
            String body = "Xin chào " + reg.getUser().getFullName() + ",\n\n"
                    + "ZenflowYOGA xin nhắc bạn lịch tập sắp bắt đầu:\n"
                    + "- Lớp học: " + s.getYogaClass().getName() + "\n"
                    + "- Ngày học: " + s.getScheduleDate() + " (" + s.getStartTime() + " - " + s.getEndTime() + ")\n"
                    + "- Huấn luyện viên: " + instructor + "\n"
                    + "- Địa điểm: " + s.getLocation() + "\n\n"
                    + "Vui lòng có mặt trước giờ tập 10 phút để chuẩn bị thảm và khởi động nhẹ nhàng!";

            if (reg.getUser().getEmail() != null && !reg.getUser().getEmail().isBlank()) {
                emailService.sendEmail(reg.getUser().getEmail(), subject, body, "CLASS_REMINDER");
            }
            notificationService.notify(reg.getUser().getId(), "CLASS_REMINDER",
                    "Nhắc lịch tập sắp diễn ra",
                    "Lớp '" + s.getYogaClass().getName() + "' sẽ bắt đầu vào " + s.getScheduleDate()
                            + " lúc " + s.getStartTime() + " tại " + s.getLocation() + ".");

            reg.setReminderSentAt(now);
            registrationRepository.save(reg);
            count++;
        }
        return count;
    }
}
