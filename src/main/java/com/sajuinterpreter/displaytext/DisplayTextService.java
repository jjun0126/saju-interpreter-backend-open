package com.sajuinterpreter.displaytext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * 표시 문구 카탈로그 조회 서비스.
 *
 * <p>캐시 전략: 문구는 사실상 정적 데이터(변경 = 운영 이벤트)라 요청마다 DB 를 칠 이유가
 * 없다. 카탈로그+locale 단위로 메모리에 5분 캐시한다. 별도 캐시 인프라(Redis 등)를
 * 두지 않는 이유는 데이터가 작고(카탈로그당 수십 행) 갱신 지연 5분이 허용되기 때문이다.
 * 컨트롤러의 HTTP Cache-Control 과 이중으로 걸리므로 문구 변경은 최대 약 10분 안에 반영된다.
 *
 * <p>locale fallback: 요청 locale 이 ko 가 아니면 ko 를 먼저 깔고 요청 locale 로 덮는다.
 * 번역이 누락된 조각은 ko 로 노출된다(프로젝트 다국어 표준).
 */
@Service
@RequiredArgsConstructor
public class DisplayTextService {

    private static final String DEFAULT_LOCALE = "ko";

    // 인프로세스 TTL 캐시 제거(2026-08-02). 어드민이 값을 바꿔도 이 프로세스는 알 방법이 없어
    // 최대 TTL 만큼 옛 값이 나갔다. 조회 대상이 수십 행이라 매번 읽어도 비용이 사실상 0 이다.
    private final DisplayTextResourceRepository displayTextResourceRepository;

    /**
     * 카탈로그 하나를 entryKey -> (partKey -> text) 중첩 맵으로 돌려준다.
     *
     * <p>존재하지 않는 catalogKey 면 빈 맵이다. 예외로 막지 않는 이유: 프론트는 빈 응답이면
     * 번들에 내장된 기본 문구로 그대로 동작하도록 설계돼 있어(fallback), 카탈로그 미등록이
     * 화면 장애로 번질 이유가 없다.
     */
    @Transactional(readOnly = true)
    public Map<String, Map<String, String>> getCatalogEntries(String catalogKey, String requestedLocale) {
        String normalizedLocale = normalizeLocale(requestedLocale);
        return loadEntriesWithFallback(catalogKey, normalizedLocale);
    }

    private Map<String, Map<String, String>> loadEntriesWithFallback(String catalogKey, String locale) {
        Map<String, Map<String, String>> merged = new HashMap<>();
        mergeInto(merged, displayTextResourceRepository.findAllByCatalogKeyAndLocale(catalogKey, DEFAULT_LOCALE));
        if (!DEFAULT_LOCALE.equals(locale)) {
            mergeInto(merged, displayTextResourceRepository.findAllByCatalogKeyAndLocale(catalogKey, locale));
        }
        return merged;
    }

    private void mergeInto(Map<String, Map<String, String>> target, List<DisplayTextResource> resources) {
        for (DisplayTextResource resource : resources) {
            target.computeIfAbsent(resource.getEntryKey(), ignoredKey -> new HashMap<>())
                    .put(resource.getPartKey(), resource.getTextValue());
        }
    }

    /**
     * locale 값을 소문자 언어 코드로 정규화한다. 비었거나 형식이 이상하면 ko 로 본다.
     * 허용 형식: 영문 소문자 2~10자 (ko / en / ja / zh-hans 수준까지).
     */
    private String normalizeLocale(String requestedLocale) {
        if (requestedLocale == null || requestedLocale.isBlank()) {
            return DEFAULT_LOCALE;
        }
        String lowered = requestedLocale.toLowerCase();
        if (!lowered.matches("[a-z][a-z0-9-]{1,9}")) {
            return DEFAULT_LOCALE;
        }
        return lowered;
    }

}
