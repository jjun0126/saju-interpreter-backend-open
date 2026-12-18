package com.sajuinterpreter.notification.entity;

import com.sajuinterpreter.common.entity.BaseCreationEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * 인앱 알림.
 *
 * 로그인 사용자에게 표시할 알림 1건을 보관한다. 통변 생성 종료 시 요청한 본인에게 남기는 것이
 * 현재 유일한 용도다. 조회는 항상 user_id로 스코프되므로 타인의 알림이 노출되지 않는다.
 *
 * ORM 원칙: 연관 객체 매핑을 쓰지 않고 식별자(user_id)만 Long으로 보유한다. reference_type/
 * reference_id는 원본을 가리키는 lookup 값이며 FK로 묶지 않는다(다양한 도메인을 가리킬 수 있고,
 * 알림이 원본보다 오래 남을 수 있다).
 */
@Entity
@Table(name = "notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Notification extends BaseCreationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_id")
    private Long notificationId;

    // 수신자 회원 FK. 연관 객체 매핑 대신 식별자 값만 보유한다.
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 40)
    private NotificationType type;

    // 원본 참조 종류 (예: INTERPRETATION_REQUEST). FK가 아니라 문자열 lookup.
    @Column(name = "reference_type", length = 40)
    private String referenceType;

    // 원본 참조 PK (예: interpretation_request_id).
    @Column(name = "reference_id")
    private Long referenceId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "message", nullable = false, length = 11104)
    private String message;

    // 완료 당시 확정한 결과 링크. 기존 reference는 화면 갱신 신호로 보존한다.
    @Column(name = "target_url", length = 500)
    private String targetUrl;

    // 화면 우하단 토스트 표시 여부. 알림함 노출/웹푸시 전송 여부와는 독립적이다.
    // 상품 설정을 완료 시점에 스냅샷으로 남겨, 이후 어드민 설정 변경이 과거 알림을 뒤집지 않게 한다.
    @Column(name = "show_toast", nullable = false)
    @Builder.Default
    private boolean showToast = false;

    // 읽음 여부. 미확인(false) 알림만 전역 폴러가 조회한다.
    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private boolean isRead = false;

    // 읽음 처리된 시각. 미확인 상태에서는 null.
    @Column(name = "read_at")
    private Instant readAt;

    /**
     * 읽음 처리한다. 이미 읽은 알림에 다시 호출돼도 read_at만 최신 시각으로 갱신될 뿐 부작용은 없다.
     *
     * @param readInstant 읽음 처리 시각
     */
    public void markRead(Instant readInstant) {
        this.isRead = true;
        this.readAt = readInstant;
    }
}
