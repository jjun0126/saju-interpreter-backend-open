package com.sajuinterpreter.homemenu;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sajuinterpreter.common.response.ApiResponse;

import lombok.RequiredArgsConstructor;

/**
 * 홈 메뉴 구성 공개 API.
 *
 * <ul>
 *   <li>GET /api/home-menu — 활성 홈 타일 목록(순서대로). 게스트 허용.</li>
 * </ul>
 *
 * <p>게스트 허용 이유: 홈은 비로그인 진입점이라 로그인 전에 타일을 그려야 하고, 담긴 값도
 * 전부 공개 화면 구성 정보뿐이라 보호할 것이 없다. display-texts 와 동일한 성격.
 *
 * <p>연도 궁합의 혼잡 상태가 함께 내려가므로 캐시하지 않는다. 홈은 마운트 중에도 30초마다
 * 다시 읽어 준비중 전환과 재개를 반영한다.
 */
@RestController
@RequestMapping("/api/home-menu")
@RequiredArgsConstructor
public class HomeMenuController {

    private final HomeMenuService homeMenuService;

    @GetMapping
    public ResponseEntity<ApiResponse<HomeMenuResponse>> getHomeMenu() {
        List<HomeMenuItemView> items = homeMenuService.getEnabledMenu();
        return ResponseEntity.ok()
                .header("Cache-Control", "no-store")
                .body(ApiResponse.success(new HomeMenuResponse(items)));
    }

    /**
     * @param items 활성 홈 타일 목록. 비어 있으면 프론트가 내장 기본 타일로 동작한다.
     */
    public record HomeMenuResponse(List<HomeMenuItemView> items) {
    }
}
