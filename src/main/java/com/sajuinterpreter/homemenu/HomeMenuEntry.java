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
 * 홈(랜딩) 진입 카드 한 칸의 노출 설정.
 *
 * <p>홈 타일(사주/궁합/수다방/실험실, 그리고 사주를 나눈 다람쥐/스승)의 그림(픽셀 씬)과
 * 라우트, 로그인 분기는 프론트 코드가 menu_key 로 보유한다. 이 테이블은 그 위에 얹는
 * 오버레이로, 노출 여부/순서/라벨/캡션/대상 상품만 코드 배포 없이 어드민이 제어한다.
 *
 * <p>상품(다람쥐/스승) 자체는 새로 만들지 않고 기존 통변 카탈로그(product /
 * interpretation_item)를 재사용한다. 사주 타일은 targetProductId 로 어떤 Product 를
 * 보여줄지 가리킨다(비-사주 타일은 null).
 *
 * <p>컨슈머 백엔드는 이 테이블을 읽기만 한다. 쓰기(시드/편집)는 Flyway 와 어드민 백엔드가
 * 담당한다. display_text_resource 와 동일한 운영 데이터 성격이라 서비스 계층에서 캐시한다.
 */
@Entity
@Table(name = "home_menu_entry")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HomeMenuEntry extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "home_menu_entry_id")
    private Long homeMenuEntryId;

    /** 타일 식별 key. 프론트가 이 값으로 씬/라우트/로그인 분기를 코드에서 매핑한다. */
    @Column(name = "menu_key", nullable = false, length = 64)
    private String menuKey;

    /** 노출 여부. false 면 홈에서 숨긴다(예: 콘텐츠 준비 전인 스승 사주). */
    @Column(name = "is_enabled", nullable = false)
    private boolean isEnabled;

    /** 노출 순서. 작을수록 앞. 재정렬 여유를 위해 시드는 10 간격을 쓴다. */
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    /** 라벨 덮어쓰기. null 이면 프론트 코드의 기본 라벨을 쓴다. */
    @Column(name = "label_override", length = 60)
    private String labelOverride;

    /** 캡션(부제) 덮어쓰기. null 이면 프론트 코드의 기본 캡션을 쓴다. */
    @Column(name = "caption_override", length = 120)
    private String captionOverride;

    /** 사주 타일이 가리킬 통변 카탈로그 Product id. 비-사주 타일은 null. */
    @Column(name = "target_product_id")
    private Long targetProductId;

    /** 이 버전 이상 클라이언트에서만 노출(구버전 가드). 미사용 시 null. */
    @Column(name = "min_client_version", length = 20)
    private String minClientVersion;

    /** 목적지 타입(sajuReading / compatibility / chat / lab). 프론트가 이걸로 라우팅한다. */
    @Column(name = "template_type", length = 32)
    private String templateType;

    /**
     * 로그인 필요 여부 오버라이드. null 이면 프론트 코드의 목적지별 기본값을 쓴다.
     * true/false 면 어드민이 배포 없이 타일 단위로 로그인 게이트를 강제한 것이다.
     */
    @Column(name = "requires_login_override")
    private Boolean requiresLoginOverride;

    /**
     * 이 타일로 진입한 구매의 캐시(도토리) 판매가(V240). null 이면 상품 기본가를 쓴다.
     * 같은 상품이라도 타일마다 다른 가격(한시 할인)을 걸 수 있게 판매가는 채널(타일)이 소유한다.
     */
    @Column(name = "sale_price_cash")
    private Integer salePriceCash;

    /** 이 타일로 진입한 구매의 포인트 판매가(V240). null 이면 상품 기본가를 쓴다. */
    @Column(name = "sale_price_point")
    private Integer salePricePoint;
}
