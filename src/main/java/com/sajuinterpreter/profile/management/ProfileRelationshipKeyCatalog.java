package com.sajuinterpreter.profile.management;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 명식 관계 프리셋 key 카탈로그 - 선택지의 단일 출처(2026-08-05, 운영설정 CSV 폐기).
 *
 * 원칙:
 * - DB(saju_profiles.relationship_key)에는 항상 이 카탈로그의 key 만 저장한다(V162).
 * - 한글 라벨은 화면 표시 전용이며 여기의 key -> label 매핑에서 조회한다.
 * - 궁합/채팅의 relationshipType 과 같은 값 체계를 쓴다. 겹치는 관계(partner/spouse/friend/colleague)는
 *   같은 key 를 공유하고, family 는 명식 도메인에서 출발해 채팅 멘션에도 허용된다.
 * - 프리셋에 없는 관계는 기타(직접입력)로 custom_relationship_label 에 저장한다(key 는 NULL).
 *
 * 프리셋 추가/삭제 절차:
 * - 추가: PRESET_LABELS_BY_KEY 에 한 줄 추가 -> 배포. 프론트는 이 목록을 API 로 받아 그리므로
 *   프론트 배포는 필요 없다. 채팅 멘션에도 허용하려면 ChatParticipantService 의 화이트리스트와
 *   CompatibilityInterpretationPromptBuilder 의 라벨 매핑에 같은 key 를 추가한다.
 * - 삭제(노출 중단): PRESET_LABELS_BY_KEY 에서 빼되, 기존 데이터 표시를 위해 labelOf 폴백이
 *   key 원문을 돌려주므로 화면이 깨지지는 않는다. 과거 key 라벨을 유지하고 싶으면
 *   RETIRED_LABELS_BY_KEY 에 옮겨 둔다.
 * - key 는 한 번 배포되면 rename 하지 않는다(기존 행이 고아가 된다). 라벨만 바꾼다.
 */
public final class ProfileRelationshipKeyCatalog {

    /** 본인 명식 전용 key. is_self=true 명식에만 저장을 허용한다. */
    public static final String SELF_RELATIONSHIP_KEY = "self";

    /**
     * 노출 순서 유지 프리셋 목록(key -> 한글 라벨).
     * LinkedHashMap 이므로 선언 순서가 곧 화면 노출 순서다.
     */
    private static final Map<String, String> PRESET_LABELS_BY_KEY = createPresetLabels();

    /**
     * 새 등록 화면에서는 겹치는 선택지를 숨기되, 이미 저장된 명식의 관계명은 그대로 읽힌다.
     * key 를 지우는 대신 여기로 옮겨야 과거 명식이 원문 key(olderSibling 등)로 보이지 않는다.
     */
    private static final Map<String, String> RETIRED_LABELS_BY_KEY = Map.of(
            "father", "아버지",
            "mother", "어머니",
            "son", "아들",
            "daughter", "딸",
            "olderSibling", "손위 형제·자매",
            "youngerSibling", "손아래 형제·자매",
            "spouse", "배우자",
            "otherIsMaster", "스승",
            "otherIsStudent", "제자",
            "otherFamily", "기타 가족"
    );

    private static Map<String, String> createPresetLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put(SELF_RELATIONSHIP_KEY, "본인");
        // 계산 분류와 LLM 단서가 같은 관계는 하나의 선택지로 합친다.
        // 부모/자녀만 위계 방향이 반대이고, 형제는 나이와 무관하게 대등(비겁)이다.
        labels.put("otherIsParent", "부모");
        labels.put("otherIsChild", "자녀");
        labels.put("sibling", "형제·자매");
        labels.put("partner", "연인·배우자");
        labels.put("friend", "친구");
        labels.put("colleague", "직장동료");
        return labels;
    }

    private ProfileRelationshipKeyCatalog() {
    }

    /** 프리셋 key 인지 검사한다(저장 검증용). */
    public static boolean isPresetKey(String relationshipKey) {
        // 은퇴한 키는 새로 고를 수 없지만, 기존 명식을 수정·저장할 때는 호환한다.
        return relationshipKey != null && (PRESET_LABELS_BY_KEY.containsKey(relationshipKey)
                || RETIRED_LABELS_BY_KEY.containsKey(relationshipKey));
    }

    /**
     * key 의 한글 라벨을 돌려준다. 은퇴한 key 는 은퇴 라벨로, 그 밖의 모르는 값은
     * key 원문 그대로 돌려준다(과거 데이터 표시가 깨지지 않게 하는 폴백).
     */
    public static String labelOf(String relationshipKey) {
        if (relationshipKey == null) {
            return null;
        }
        String presetLabel = PRESET_LABELS_BY_KEY.get(relationshipKey);
        if (presetLabel != null) {
            return presetLabel;
        }
        return RETIRED_LABELS_BY_KEY.getOrDefault(relationshipKey, relationshipKey);
    }

    /**
     * 화면 선택지 목록(노출 순서 유지). self 는 제외한다 - 본인 명식 등록 시 서버가 자동으로
     * 지정하는 값이라 사용자가 고르는 선택지가 아니다(채팅 멘션 관계 선택에서도 마찬가지).
     */
    public static List<ProfileRelationshipOption> selectablePresetOptions() {
        return PRESET_LABELS_BY_KEY.entrySet().stream()
                .filter(entry -> !SELF_RELATIONSHIP_KEY.equals(entry.getKey()))
                .map(entry -> new ProfileRelationshipOption(entry.getKey(), entry.getValue()))
                .toList();
    }

    /** 선택지 응답 한 건(key + 표시 라벨). */
    public record ProfileRelationshipOption(String key, String label) {
    }
}
