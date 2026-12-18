package com.sajuinterpreter.homemenu;

import java.time.Duration;
import java.util.Optional;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sajuinterpreter.homemenu.HomeMenuImageService.HomeMenuImageContent;

import lombok.RequiredArgsConstructor;
import jakarta.validation.constraints.Positive;

/**
 * 홈 타일 그림 서빙 API.
 *
 * <ul>
 *   <li>GET /api/home-menu/images/{homeMenuImageId}?v={내용해시앞자리} — 이미지 바이트. 게스트 허용.</li>
 * </ul>
 *
 * <p>게스트 허용 이유: 홈은 비로그인 진입점이고, 담긴 것도 운영자가 공개용으로 올린 그림뿐이라
 * 보호할 대상이 없다. /api/home-menu 와 같은 성격이다.
 *
 * <p>이 엔드포인트는 ApiResponse 봉투를 쓰지 않는다. img 태그가 직접 부르는 바이너리 자원이라
 * JSON 봉투를 씌울 수 없다. 실패는 HTTP 상태코드로만 표현한다.
 *
 * <p>캐시 정책이 두 갈래인 이유:
 * <ul>
 *   <li>요청 버전이 현재 내용과 일치 - 1년 immutable. 내용이 바뀌면 URL 이 바뀌므로 안전하다.</li>
 *   <li>버전이 없거나 옛 버전 - 5분. 예전에 퍼진 URL 을 영구 고착시키지 않기 위해서다.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/home-menu/images")
@RequiredArgsConstructor
public class HomeMenuImageController {

    private static final Duration IMMUTABLE_CACHE_DURATION = Duration.ofDays(365);
    private static final Duration REVALIDATING_CACHE_DURATION = Duration.ofMinutes(5);

    private final HomeMenuImageService homeMenuImageService;

    @GetMapping("/{homeMenuImageId}")
    public ResponseEntity<byte[]> getImage(
            @PathVariable @Positive Long homeMenuImageId,
            @RequestParam(name = "v", required = false) String requestedVersion,
            @RequestHeader(name = "If-None-Match", required = false) String ifNoneMatch) {

        Optional<HomeMenuImageContent> found = homeMenuImageService.getImage(homeMenuImageId, requestedVersion);
        if (found.isEmpty()) {
            // 그림이 지워졌거나 없는 id. 프론트는 이미지 로드 실패 시 도트 씬으로 되돌아간다.
            return ResponseEntity.notFound().build();
        }

        HomeMenuImageContent content = found.get();
        String entityTag = "\"" + content.contentHash() + "\"";
        CacheControl cacheControl = content.matchesVersion(requestedVersion) && requestedVersion != null
                ? CacheControl.maxAge(IMMUTABLE_CACHE_DURATION).cachePublic().immutable()
                : CacheControl.maxAge(REVALIDATING_CACHE_DURATION).cachePublic();

        // 브라우저가 보낸 ETag 가 현재 내용과 같으면 바이트를 다시 보내지 않는다.
        if (entityTag.equals(ifNoneMatch)) {
            return ResponseEntity.status(304).eTag(entityTag).cacheControl(cacheControl).build();
        }

        return ResponseEntity.ok()
                .eTag(entityTag)
                .cacheControl(cacheControl)
                .contentType(MediaType.parseMediaType(content.contentType()))
                .contentLength(content.imageBytes().length)
                .body(content.imageBytes());
    }
}
