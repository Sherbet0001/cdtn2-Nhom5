package com.vlu.freelance.service;

import com.vlu.freelance.entity.Notification;
import com.vlu.freelance.exception.ForbiddenException;
import com.vlu.freelance.exception.ResourceNotFoundException;
import com.vlu.freelance.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    /**
     * Tạo thông báo mới cho người dùng
     */
    @Transactional
    public Notification createNotification(Long userId, String title, String content) {
        Notification notification = new Notification(userId, title, content);
        return notificationRepository.save(notification);
    }

    /**
     * FR-06: Lấy danh sách thông báo của người dùng hiện tại
     */
    public Page<Notification> getMyNotifications(Long userId, Pageable pageable) {
        return notificationRepository.findByUserId(userId, pageable);
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    /**
     * FR-06: Đánh dấu đã đọc một thông báo
     */
    @Transactional
    public Notification markAsRead(Long id, Long userId) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo với ID: " + id));
        if (!notification.getUserId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền thao tác thông báo này");
        }
        notification.setIsRead(true);
        return notificationRepository.save(notification);
    }

    /**
     * FR-06: Đánh dấu đã đọc toàn bộ thông báo
     */
    @Transactional
    public int markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndIsReadFalse(userId);
        unread.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(unread);
        return unread.size();
    }
}
