package com.sajuinterpreter.displaytext;

import com.sajuinterpreter.common.entity.BaseAuditEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 화면 표시 문구 한 조각.
 *
 * <p>코드 배포 없이 문구를 관리하고, locale 행 추가만으로 다국어를 확장하기 위한
 * 범용 문구 저장소다. 1차 대상은 단톡방 궁합의 일주 카드 문구이며(V126 seed),
 * 다른 문구 카탈로그는 이후 seed 마이그레이션으로 이 테이블에 합류한다.
 *
 * <p>원칙: 여기에는 원문 문자열만 담는다. 문장 조립(주격 조사 판정, 별명 합성,
 * 템플릿 결합)은 언어별 문법 차이가 있으므로 프론트 코드가 담당한다.
 *
 * <p>키 구조:
 * <ul>
 *   <li>catalogKey - 문구 묶음. 프론트가 한 번에 받아가는 단위 (예: groupMatchDayPillarDescription)</li>
 *   <li>entryKey - 묶음 안의 항목. 도메인 key 를 점(.)으로 조합 (예: stem.gap / branch.ja / season.in)</li>
 *   <li>partKey - 항목 안의 문구 조각 (예: natureName / subject / traitSentence)</li>
 *   <li>locale - ko / en / ja ... 요청 locale 에 없으면 서비스가 ko 로 fallback 한다</li>
 * </ul>
 */
@Entity
@Table(name = "display_text_resource")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class DisplayTextResource extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "display_text_resource_id")
    private Long displayTextResourceId;

    @Column(name = "catalog_key", nullable = false, length = 80)
    private String catalogKey;

    @Column(name = "entry_key", nullable = false, length = 80)
    private String entryKey;

    @Column(name = "part_key", nullable = false, length = 50)
    private String partKey;

    @Column(name = "locale", nullable = false, length = 10)
    private String locale;

    @Column(name = "text_value", nullable = false, columnDefinition = "TEXT")
    private String textValue;

    /**
     * 문구 값을 바꾼다. 어드민 편집 경로(DisplayTextAdminService) 전용이며,
     * 호출 전에 반드시 이전 값을 display_text_revision 에 남긴다.
     */
    public void updateTextValue(String textValue) {
        this.textValue = textValue;
    }
}
