package com.sajuinterpreter.displaytext;

import java.time.Duration;
import java.util.Map;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sajuinterpreter.common.response.ApiResponse;

import lombok.RequiredArgsConstructor;

/**
 * 화면 표시 문구 카탈로그 공개 API.
 *
 * <ul>
 *   <li>GET /api/display-texts/{catalogKey}?locale=ko — 카탈로그 일괄 조회 (게스트 허용)</li>
 * </ul>
 *
 * <p>게스트 허용인 이유: 이 문구는 화면 그 자체라 비로그인 진입 경로(단톡방 궁합 게스트 참여)에서도
 * 필요하고, 담긴 값도 전부 공개 화면에 그대로 노출되는 문자열뿐이라 보호할 것이 없다.
 *
 * <p>HTTP 캐시 5분: 서비스 계층의 메모리 캐시(5분)와 합쳐 문구 변경은 최대 약 10분 안에
 * 사용자에게 반영된다. 문구는 그 정도 지연이 허용되는 데이터다.
 */
@RestController
@RequestMapping("/api/display-texts")
@RequiredArgsConstructor
public class DisplayTextController {

    private final DisplayTextService displayTextService;

    @GetMapping("/{catalogKey}")
    public ResponseEntity<ApiResponse<DisplayTextCatalogResponse>> getCatalog(
            @PathVariable String catalogKey,
            @RequestParam(required = false) String locale
    ) {
        Map<String, Map<String, String>> entries = displayTextService.getCatalogEntries(catalogKey, locale);
        DisplayTextCatalogResponse responseBody = new DisplayTextCatalogResponse(catalogKey, entries);
        return ResponseEntity.ok()
                // HTTP 캐시 5분 -> no-store(2026-08-02).
                //
                // 이 헤더는 브라우저와 중간 캐시에 박히므로, 서버 쪽 캐시를 걷어내도
                // 문구 변경이 최대 5분 더 안 보였다. 어드민에서 문구를 고치고 새로고침해도
                // 안 바뀌는 증상의 남은 절반이 이것이다.
                // 조회 비용이 수십 행 SELECT 한 번이라 캐시로 지킬 것이 없다.
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success(responseBody));
    }

    /**
     * @param entries entryKey -> (partKey -> text). 미등록 카탈로그면 빈 맵이다
     *                (프론트는 빈 맵이면 내장 기본 문구로 동작한다).
     */
    public record DisplayTextCatalogResponse(
            String catalogKey,
            Map<String, Map<String, String>> entries
    ) {
    }
}
