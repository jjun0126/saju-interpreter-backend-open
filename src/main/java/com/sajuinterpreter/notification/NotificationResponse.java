package com.sajuinterpreter.notification;

import com.sajuinterpreter.notification.entity.Notification;

import java.time.Instant;

/**
 * 알림 조회 응답 DTO.
 *
 * type은 enum 이름(키)으로 내려 프론트가 분기하고, title/message는 화면에 그대로 표시한다.
 * reference_type/reference_id는 클릭 시 원본으로 이동할 때 쓴다.
 */
public record NotificationResponse(
        Long notificationId,
        String type,
        String title,
        String message,
        String referenceType,
        Long referenceId,
        boolean showToast,
        boolean read,
        Instant createdAt,
        String targetUrl
) {

    public NotificationResponse(Long notificationId, String type, String title, String message,
                                String referenceType, Long referenceId, boolean showToast,
                                boolean read, Instant createdAt) {
        this(notificationId, type, title, message, referenceType, referenceId, showToast, read, createdAt, null);
    }

    /**
     * 엔티티를 응답 DTO로 변환한다.
     */
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getNotificationId(),
                notification.getType().name(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getReferenceType(),
                notification.getReferenceId(),
                notification.isShowToast(),
                notification.isRead(),
                notification.getCreatedAt(), notification.getTargetUrl());
    }
}
