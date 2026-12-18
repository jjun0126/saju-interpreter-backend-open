package com.sajuinterpreter.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.Instant;

/**
 * 생성 후 수정이 발생하는 테이블용 감사 베이스.
 *
 * BaseCreationEntity(created_at / created_by)를 확장해 수정 시각/주체(updated_at / updated_by)를
 * 더한다. 즉 이 베이스를 상속하면 생성/수정 4개 감사 컬럼을 모두 갖는다. 상태가 변하는
 * 도메인 테이블(프로필, 통변 요청, 잔액/지갑, 알림, 카탈로그 등)이 이 베이스를 상속한다.
 *
 * INSERT 이후 절대 UPDATE 되지 않는 append-only 테이블(원장, 동결 결과/스냅샷, 이벤트 로그)은
 * 수정 컬럼이 의미 없으므로 이 클래스 대신 부모인 BaseCreationEntity 를 직접 상속한다.
 *
 * 컬럼 의미:
 *   updated_at - INSERT 및 UPDATE 시 자동 갱신. @LastModifiedDate.
 *   updated_by - 마지막으로 수정한 actor(users.user_id 식별자 값). @LastModifiedBy.
 *
 * created_at / created_by 의 의미와 actor 규칙(사람이면 user_id, 비요청 경로면 SYSTEM id 0),
 * DTO 비노출 원칙은 BaseCreationEntity 주석을 참조한다.
 */
@Getter
@MappedSuperclass
public abstract class BaseAuditEntity extends BaseCreationEntity {

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @LastModifiedBy
    @Column(name = "updated_by", nullable = false)
    private Long updatedBy;

    /**
     * 추적 대상 필드 변경 없이도 updated_at 을 현재 시각으로 강제 갱신한다("touch" 의미).
     *
     * @LastModifiedDate 는 엔티티가 dirty(추적 필드 변경)일 때만 @PreUpdate 에서 채워진다. 값이
     * 실제로 바뀌지 않는 재방문/재조회 동작에서 갱신 시각만 올리려면, 이 메서드로 updated_at 을
     * 직접 건드려 dirty 를 유발해야 UPDATE 가 발생하고 감사 리스너(updated_by 포함)가 동작한다.
     * 최종 updated_at 값은 리스너가 덮어쓴다(여기서 넣는 값은 dirty 유발 용도).
     */
    protected void touchUpdatedAt() {
        this.updatedAt = Instant.now();
    }
}
