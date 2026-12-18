// 공개용 소스 발췌본입니다. 생략 범위는 docs/publication-scope.md를 참고하세요.
package com.sajuinterpreter.notification;

import com.sajuinterpreter.notification.entity.Notification;
import com.sajuinterpreter.notification.entity.NotificationRepository;
import com.sajuinterpreter.notification.entity.NotificationType;
import com.sajuinterpreter.notification.push.WebPushDeliveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * 알림 생성/조회/읽음 처리 서비스.
 *
 * - create: 다른 도메인(예: 통변 정산)이 호출하는 내부 생성. 호출 트랜잭션에 합류한다(REQUIRED).
 *   따라서 통변 결과 저장과 같은 트랜잭션에서 생성하면, 결과가 커밋될 때 알림도 함께 커밋된다.
 * - findUnread / countUnread: 앱 진입과 수동 새로고침이 쓰는 본인 미확인 조회. user_id로만 필터한다.
 * - markRead / markAllRead: 본인 알림 읽음 처리.
 *
 * 알림 도메인은 다른 도메인의 enum/엔티티를 import 하지 않는다. 표시 문구(title/message)와
 * 참조(referenceType/referenceId)는 호출 측이 만들어 넘긴다(결합도 최소화).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    // 앱 진입/수동 복구 1회 조회 상한. 미확인 알림이 쌓여도 응답이 과도하게 커지지 않게 한다.
    private static final int UNREAD_FETCH_LIMIT = 100;
    private static final Set<String> DATE_CONVERSATION_TOAST_REFERENCES = Set.of(
            "DATE_SELF_INTEREST", "DATE_SELF_CHAT", "DATE_CONVERSATION", "LABORATORY_MATCHMAKING_THREAD");

    private static boolean showDateConversationToast(String referenceType) {
        return referenceType != null && DATE_CONVERSATION_TOAST_REFERENCES.contains(referenceType);
    }

    private final NotificationRepository notificationRepository;
    private final WebPushDeliveryService webPushDeliveryService;

    /**
     * 알림 1건을 생성한다. 호출 측 트랜잭션에 합류한다.
     *
     * @param userId        수신자 회원 ID
     * @param type          알림 종류
     * @param title         제목(화면 표시)
     * @param message       본문(화면 표시)
     * @param referenceType 원본 참조 종류(예: "INTERPRETATION_REQUEST"), 없으면 null
     * @param referenceId   원본 참조 PK, 없으면 null
     */
    @Transactional
    public void create(Long userId, NotificationType type, String title, String message,
                       String referenceType, Long referenceId) {
        create(userId, type, title, message, referenceType, referenceId,
                type == NotificationType.MATCHMAKING && showDateConversationToast(referenceType));
    }

    /**
     * 알림함에는 모든 알림을 남기며 상품 완료 설정 또는 데이트 대화 정책에 따라 토스트를 표시한다.
     * showToast 값은 알림 생성 시점에 확정한 표시 정책 스냅샷이다.
     */
    @Transactional
    public void create(Long userId, NotificationType type, String title, String message,
                       String referenceType, Long referenceId, boolean showToast) {
        createWithId(userId, type, title, message, referenceType, referenceId, showToast);
    }

    @Transactional
    public Long createWithId(Long userId, NotificationType type, String title, String message,
                             String referenceType, Long referenceId, boolean showToast) {
        return createWithTarget(userId, type, title, message, referenceType, referenceId, showToast, null);
    }

    @Transactional
    public Long createWithTarget(Long userId, NotificationType type, String title, String message,
                                 String referenceType, Long referenceId, boolean showToast, String targetUrl) {
        if (targetUrl != null && (!targetUrl.startsWith("/") || targetUrl.startsWith("//")
                || targetUrl.contains("\\") || targetUrl.contains("\r") || targetUrl.contains("\n"))) {
            throw new IllegalArgumentException("Notification target must be a local service path");
        }
        Notification notification = Notification.builder()
                .userId(userId)
                .type(type)
                .title(title)
                .message(message)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .targetUrl(targetUrl)
                .showToast(showToast)
                .build();
        notificationRepository.save(notification);

        pushAfterCommit(notification);

        log.info("[알림] 생성. userId={}, type={}, refType={}, refId={}, showToast={}",
                userId, type, referenceType, referenceId, showToast);
        return notification.getNotificationId();
    }

    @Transactional
    public void cancel(Long userId, Long notificationId) {
        if (notificationId == null) return;
        delete(userId, notificationId);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() {
                webPushDeliveryService.cancelInApp(userId, notificationId);
            }
        });
    }
    // 공개용 발췌: 관리자 및 타 서비스 전용 처리 생략.


    private void pushAfterCommit(Notification notification) {
        Long userId = notification.getUserId();
        // 결과와 알림 DB 행이 확정되기 전에 푸시가 먼저 보이는 경합을 막는다.
        Runnable publish = () -> webPushDeliveryService.sendOnce(
                userId, NotificationResponse.from(notification));
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publish.run();
                }
            });
        } else {
            publish.run();
        }
    }

    /**
     * 본인의 미확인 알림을 최신순으로 조회한다(최대 UNREAD_FETCH_LIMIT개).
     */
    public List<NotificationResponse> findUnread(Long userId) {
        return notificationRepository
                .findByUserIdAndIsReadFalseOrderByCreatedAtDescNotificationIdDesc(
                        userId, PageRequest.of(0, UNREAD_FETCH_LIMIT))
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

    /**
     * 본인의 미확인 알림 개수.
     */
    public long countUnread(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    /**
     * 본인 알림을 읽음/안읽음 구분 없이 최신순으로 조회한다(알림 센터용).
     *
     * @param limit 최대 조회 개수. 1~100으로 클램프한다(드롭다운 5/10, 과거 목록 50 등 호출 측이 정함).
     */
    public List<NotificationResponse> findRecent(Long userId, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        return notificationRepository
                .findByUserIdOrderByCreatedAtDescNotificationIdDesc(
                        userId, PageRequest.of(0, safeLimit))
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }
    // 공개용 발췌: 관리자 및 타 서비스 전용 처리 생략.


    /**
     * 본인 알림 1건을 영구 삭제한다(하드 삭제). 존재하지 않거나 타인 소유면 아무 일도 하지 않는다(존재 비노출).
     */
    @Transactional
    public void delete(Long userId, Long notificationId) {
        notificationRepository.findByNotificationIdAndUserId(notificationId, userId)
                .ifPresent(notificationRepository::delete);
    }

    /**
     * 본인 알림 1건을 읽음 처리한다. 존재하지 않거나 타인 소유면 아무 일도 하지 않는다.
     */
    @Transactional
    public void markRead(Long userId, Long notificationId) {
        notificationRepository.findByNotificationIdAndUserId(notificationId, userId)
                .ifPresent(notification -> notification.markRead(Instant.now()));
    }

    /**
     * 본인의 미확인 알림을 모두 읽음 처리한다.
     *
     * @return 읽음 처리된 알림 수
     */
    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllReadByUserId(userId, Instant.now());
    }
}
