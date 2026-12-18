package com.sajuinterpreter.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

/**
 * append-only(생성 후 수정되지 않는) 테이블용 감사 베이스.
 *
 * 생성 시각/주체만 기록하고 수정 컬럼(updated_at / updated_by)은 두지 않는다. 두 부류가 이 베이스를
 * 상속한다.
 *   1) INSERT 이후 절대 UPDATE 되지 않는 테이블: 원장(ledger), 생성 후 동결되는 결과/스냅샷, 이벤트/호출 로그.
 *   2) 드문 상태 변경이 있으나 그 변경을 목적 컬럼이 직접 표현해 generic updated_* 가 불필요한 테이블:
 *      예) 알림의 is_read / read_at(변경 시각과 사실을 도메인 컬럼이 담고, 변경 주체는 수신자 user_id 라 중복).
 * 어느 쪽이든 generic 수정 컬럼을 의도적으로 제외해, 갱신 추적의 가치가 generic 컬럼에 없음을
 * 타입 수준에서 드러내고, 1) 부류에서는 실수로 UPDATE 하는 코드를 억제한다.
 *
 * 수정이 발생하는 테이블은 이 클래스를 확장한 BaseAuditEntity 를 상속한다.
 *
 * 이 매핑 슈퍼클래스에 감사 리스너를 선언해 두었으므로, 이 클래스 또는 하위(BaseAuditEntity)를
 * 상속하는 모든 엔티티에 리스너가 자동 적용된다. 따라서 하위 엔티티는 별도로
 * @EntityListeners(AuditingEntityListener.class) 를 선언할 필요가 없다.
 *
 * 컬럼 의미:
 *   created_at - INSERT 시 1회 세팅, 이후 불변(updatable=false). @CreatedDate.
 *   created_by - INSERT 시점의 actor(users.user_id 식별자 값). 이후 불변(updatable=false). @CreatedBy.
 *
 * actor 규칙:
 *   값은 AuditorAware 구현이 제공한다. 인증 사용자가 있으면 그 user_id, 없으면(시스템/배치/워커 등
 *   비요청 경로) 예약 SYSTEM 계정 id(0)를 채운다. actor 의 의미는 "행을 물리적으로 생성한 주체"이지
 *   "데이터의 소유자"가 아니다. 소유자는 각 테이블의 user_id 등 별도 컬럼이 담당한다.
 *
 * 주의:
 *   - 이 컬럼들은 DB 전용 메타데이터이며 응답 DTO 에 노출하지 않는다(내부 식별자 노출 방지).
 */
@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseCreationEntity {

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @CreatedBy
    @Column(name = "created_by", nullable = false, updatable = false)
    private Long createdBy;
}
