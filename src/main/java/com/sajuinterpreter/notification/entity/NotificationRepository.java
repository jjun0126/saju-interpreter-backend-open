// 공개용 소스 발췌본입니다. 생략 범위는 docs/publication-scope.md를 참고하세요.
package com.sajuinterpreter.notification.entity;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 알림 Repository.
 *
 * 조회는 항상 user_id로 스코프해 본인 알림만 다룬다(타인 알림 노출 차단).
 */
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /**
     * 미확인 알림을 최신순으로 조회한다(전역 폴러가 사용).
     * 폭주 방지를 위해 호출 측에서 Pageable로 상한을 건다.
     */
    List<Notification> findByUserIdAndIsReadFalseOrderByCreatedAtDescNotificationIdDesc(
            Long userId, Pageable pageable);

    /**
     * 읽음/안읽음 구분 없이 본인 알림을 최신순으로 조회한다(알림 센터 드롭다운/과거 목록용).
     * 호출 측에서 Pageable로 개수 상한을 건다.
     */
    List<Notification> findByUserIdOrderByCreatedAtDescNotificationIdDesc(Long userId, Pageable pageable);

    /**
     * 미확인 알림 개수. 뱃지 표시 등에 사용한다.
     */
    long countByUserIdAndIsReadFalse(Long userId);

    /**
     * 소유권까지 함께 검증하는 단건 조회. 읽음 처리 전 본인 알림인지 확인하는 용도다.
     * 타인 알림 ID로 조회하면 빈 결과가 되어 아무 동작도 하지 않는다(존재 비노출).
     */
    Optional<Notification> findByNotificationIdAndUserId(Long notificationId, Long userId);

    /**
     * 해당 유저의 미확인 알림을 한 번에 읽음 처리한다(벌크 UPDATE).
     * 영속성 컨텍스트를 우회하므로 호출 트랜잭션 안에서만 쓰고, 이후 같은 엔티티를 재사용하지 않는다.
     *
     * @return 갱신된 행 수
     */
    @Modifying
    @Query("update Notification n set n.isRead = true, n.readAt = :readInstant "
            + "where n.userId = :userId and n.isRead = false")
    int markAllReadByUserId(@Param("userId") Long userId, @Param("readInstant") Instant readInstant);

    // 공개용 발췌: 보관기간 정리 쿼리 생략.


    // 공개용 발췌: 보관기간 정리 쿼리 생략.

}
