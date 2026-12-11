package com.yogastudio.modules.notifications;

import com.yogastudio.common.ResourceNotFoundException;
import com.yogastudio.modules.auth.User;
import com.yogastudio.modules.auth.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               EmailService emailService) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    public record NotificationDto(Long id, String title, String message, String type, Boolean isRead, LocalDateTime createdAt) {
        public static NotificationDto from(Notification n) {
            return new NotificationDto(n.getId(), n.getTitle(), n.getMessage(), n.getType(), n.getIsRead(), n.getCreatedAt());
        }
    }

    @Transactional
    public void notify(Long userId, String type, String title, String message) {
        userRepository.findById(userId).ifPresent(user -> notify(user, title, message, type, false));
    }

    @Transactional
    public void notify(User user, String title, String message, String type, boolean sendEmail) {
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type != null ? type : "SYSTEM");
        n.setIsRead(false);
        notificationRepository.save(n);

        if (sendEmail && user.getEmail() != null) {
            emailService.sendEmail(user.getEmail(), "[Yoga Daily] " + title, message, type);
        }
    }

    public List<NotificationDto> listForUser(Long userId) {
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(NotificationDto::from).toList();
    }

    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public void markRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .filter(item -> item.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo"));
        n.setIsRead(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllRead(Long userId) {
        List<Notification> list = notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId);
        list.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(list);
    }
}
