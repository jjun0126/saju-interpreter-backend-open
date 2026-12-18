package com.sajuinterpreter.homemenu;

import com.sajuinterpreter.common.entity.BaseAuditEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 홈 진입 카드 그림 한 장(home_menu_image, V144).
 *
 * <p>홈 타일의 그림은 원래 프론트 코드의 24x24 도트 문자열이 유일한 원천이었다. 이 테이블은
 * 그 위에 얹는 오버레이로, 운영자가 어드민에서 올린 이미지가 있으면 도트 씬 대신 그 이미지를
 * 그린다. 행이 없으면 기존 도트 씬으로 그대로 동작하므로, 미등록이 곧 현행 동작이다.
 *
 * <p>바이트를 DB 에 두는 이유는 V144 마이그레이션 주석에 정리돼 있다. 요지는 파드 로컬
 * 디스크가 재배포마다 비워지는 반면 총량은 1MB 미만이라 BYTEA 로 충분하다는 것이다.
 *
 * <p>컨슈머 백엔드는 이 테이블을 읽기만 한다. 쓰기(업로드/삭제)는 어드민 백엔드가 담당한다.
 * home_menu_entry 와 동일한 소유 구조다.
 */
@Entity
@Table(name = "home_menu_image")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HomeMenuImage extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "home_menu_image_id")
    private Long homeMenuImageId;

    /** 어느 홈 타일의 그림인지. home_menu_entry 와 1:1(UNIQUE). */
    @Column(name = "home_menu_entry_id", nullable = false)
    private Long homeMenuEntryId;

    /**
     * 이미지 원본 바이트.
     *
     * <p>@Lob 을 쓰지 않는다. PostgreSQL 에서 @Lob byte[] 는 bytea 가 아니라 large object(OID)
     * 로 매핑돼 별도 처리가 필요해지기 때문이다. 순수 byte[] 는 bytea 로 매핑된다.
     */
    @Column(name = "image_bytes", nullable = false)
    private byte[] imageBytes;

    /** 응답 Content-Type. 현재 허용은 image/png 하나뿐이다. */
    @Column(name = "content_type", nullable = false, length = 40)
    private String contentType;

    /** 바이트 길이. 어드민 목록에서 용량을 보여주는 데 쓴다. */
    @Column(name = "byte_size", nullable = false)
    private int byteSize;

    /** 가로 픽셀 수(업로드 시 검증한 값). */
    @Column(name = "image_width", nullable = false)
    private int imageWidth;

    /** 세로 픽셀 수(업로드 시 검증한 값). */
    @Column(name = "image_height", nullable = false)
    private int imageHeight;

    /** 내용 SHA-256 hex. 공개 URL 의 ?v= 값과 ETag 로 쓰여 캐시 무효화를 담당한다. */
    @Column(name = "content_hash", nullable = false, length = 64)
    private String contentHash;

    /** pixelated = 도트 그림(경계 보존), smooth = 일반 일러스트(보간). 프론트 렌더링에 쓴다. */
    @Column(name = "render_mode", nullable = false, length = 16)
    private String renderMode;

    /** 올린 파일 이름(참고용). 동작에는 쓰지 않는다. */
    @Column(name = "original_file_name", length = 255)
    private String originalFileName;
}
