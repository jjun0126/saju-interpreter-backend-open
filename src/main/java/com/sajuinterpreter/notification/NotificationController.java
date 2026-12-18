package com.sajuinterpreter.notification;

import com.sajuinterpreter.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import jakarta.validation.constraints.Positive;

/**
 * 인앱 알림 엔드포인트.
 *
 * - GET  /api/notifications/unread          -- 본인 미확인 알림 목록(앱 진입/사용자 확인 시 1회)
 * - POST /api/notifications/{id}/read       -- 단건 읽음 처리
 * - POST /api/notifications/read-all        -- 전체 읽음 처리
 *
 * 모두 USER 인증이 필요하다(SecurityConfig의 anyRequest().authenticated()). 인증 유저의
 * user_id로만 조회/수정하므로 타인의 알림에 접근할 수 없다.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    /**
     * 본인 미확인 알림 목록 조회.
     */
    @GetMapping("/unread")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getUnread(
            @AuthenticationPrincipal Long currentUserId) {

        List<NotificationResponse> unread = notificationService.findUnread(currentUserId);
        return ResponseEntity.ok(ApiResponse.success(unread));
    }

    /**
     * 본인 알림 최신 N개 조회(읽음 + 안읽음). 알림 센터 드롭다운(5 -> 더보기 10)과 과거 목록이 사용한다.
     * limit 미지정 시 5개. 서비스에서 1~100으로 클램프한다.
     */
    @GetMapping("/recent")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getRecent(
            @AuthenticationPrincipal Long currentUserId,
            @RequestParam(defaultValue = "5") int limit) {

        List<NotificationResponse> recent = notificationService.findRecent(currentUserId, limit);
        return ResponseEntity.ok(ApiResponse.success(recent));
    }

    /**
     * 단건 읽음 처리. 존재하지 않거나 타인 소유면 변화 없이 성공 응답한다(존재 비노출).
     */
    @PostMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(
            @AuthenticationPrincipal Long currentUserId,
            @PathVariable @Positive Long notificationId) {

        notificationService.markRead(currentUserId, notificationId);
        return ResponseEntity.ok(ApiResponse.successEmpty());
    }

    /**
     * 전체 읽음 처리.
     */
    @PostMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllRead(
            @AuthenticationPrincipal Long currentUserId) {

        notificationService.markAllRead(currentUserId);
        return ResponseEntity.ok(ApiResponse.successEmpty());
    }

    /**
     * 단건 삭제(하드 삭제). 클릭 시 사라지는 게 아니라, 사용자가 명시적으로 X를 눌렀을 때만 호출한다.
     * 존재하지 않거나 타인 소유면 변화 없이 성공 응답한다(존재 비노출).
     */
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @AuthenticationPrincipal Long currentUserId,
            @PathVariable @Positive Long notificationId) {

        notificationService.delete(currentUserId, notificationId);
        return ResponseEntity.ok(ApiResponse.successEmpty());
    }
}
