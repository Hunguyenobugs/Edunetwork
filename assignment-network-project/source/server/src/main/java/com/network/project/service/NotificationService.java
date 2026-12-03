package com.network.project.service;

import com.network.project.dto.NotificationDto;
import com.network.project.entity.Notification;
import com.network.project.entity.User;
import com.network.project.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(NotificationRepository notificationRepository, SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public void sendNotification(User user, String title, String content, String link) {
        Notification notification = new Notification(user, title, content, link);
        Notification saved = notificationRepository.save(notification);

        NotificationDto.NotificationResponse response = new NotificationDto.NotificationResponse(
                saved.getId(),
                saved.getTitle(),
                saved.getContent(),
                saved.getLink(),
                saved.isRead(),
                saved.getCreatedAt()
        );

        // Day thoi gian thuc qua WebSocket den kenh ca nhan cua nguoi dung
        try {
            messagingTemplate.convertAndSendToUser(
                    user.getEmail(),
                    "/queue/notifications",
                    response
            );
        } catch (Exception e) {
            log.warn("Khong the day thong bao qua WebSocket cho {}: {}", user.getEmail(), e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationDto.NotificationResponse> getMyNotifications(User user, int page, int size) {
        Slice<Notification> slice = notificationRepository.findByUserOrderByCreatedAtDesc(user, PageRequest.of(page, size));
        return slice.getContent().stream().map(n -> new NotificationDto.NotificationResponse(
                n.getId(), n.getTitle(), n.getContent(), n.getLink(), n.isRead(), n.getCreatedAt()
        )).toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(User user) {
        return notificationRepository.countByUserAndIsReadFalse(user);
    }

    @Transactional
    public void markAllAsRead(User user) {
        notificationRepository.markAllAsRead(user);
    }

    @Transactional
    public void markAsReadById(User user, Long id) {
        notificationRepository.markAsReadById(id, user);
    }
}
