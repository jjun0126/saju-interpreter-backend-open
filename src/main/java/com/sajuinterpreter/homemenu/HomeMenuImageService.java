package com.sajuinterpreter.homemenu;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * 홈 타일 그림 서빙 서비스.
 *
 * <p>그림은 홈을 여는 모든 방문자가 받아가는 정적 자원이라 요청마다 BYTEA 를 읽을 이유가 없다.
 * 타일 수가 소수(현재 5개 내외)이고 장당 수십 KB 라 전량을 메모리에 올려도 1MB 를 넘지 않으므로,
 * 목록 캐시와 같은 5분 TTL 로 바이트째 캐시한다.
 *
 * <p>운영자가 그림을 바꾸면 내용 해시가 달라진다. 요청에 실려 온 버전이 캐시된 해시와 다르면
 * TTL 이 남아 있어도 DB 를 다시 읽는다. 이 규칙이 없으면 그림을 교체한 직후 최대 5분 동안
 * "새 URL 로 옛 그림"이 나가고, 그 응답이 immutable 로 캐시돼 사실상 영구 고착된다.
 *
 * <p><b>이 캐시가 성립하는 전제(2026-08-02)</b>: 새 버전 문자열이 URL 에 실려 와야 위 규칙이 작동한다.
 * 그 URL 은 HomeMenuService.getEnabledMenu() 가 만든다. 그런데 그쪽에 5분 TTL 캐시가 있던 동안에는
 * 그림을 바꿔도 <b>옛 버전이 박힌 옛 URL</b> 이 계속 나갔고, 브라우저는 옛 URL 을 요청하니
 * 여기서도 당연히 캐시가 맞았다. 즉 이 클래스의 무효화 장치가 통째로 무력화돼 있었다.
 * 그 캐시를 걷어낸 뒤에야 여기 버전 대조가 실제로 동작한다.
 * 이 캐시를 남긴 이유도 그것이다 - 무효화 수단이 있고, 대상이 바이트라 재조회 비용이 실제로 있다.
 * 앞으로 HomeMenuService 에 캐시를 다시 넣으려 한다면 이 의존을 먼저 볼 것.
 */
@Service
@RequiredArgsConstructor
public class HomeMenuImageService {

    private static final Duration CACHE_TIME_TO_LIVE = Duration.ofMinutes(5);

    /**
     * 캐시 항목 수 상한.
     *
     * <p>공개 엔드포인트라 존재하지 않는 id 로도 호출될 수 있다. 없는 id 는 캐시하지 않지만,
     * 그림 수가 늘어나는 경우까지 감안해 상한을 두고 넘으면 통째로 비운다(LRU 를 도입할 만큼
     * 큰 대상이 아니다).
     */
    private static final int MAXIMUM_CACHE_ENTRY_COUNT = 64;

    private final HomeMenuImageRepository homeMenuImageRepository;

    private final ConcurrentHashMap<Long, CachedImage> cacheByImageId = new ConcurrentHashMap<>();

    /**
     * 그림 한 장을 돌려준다.
     *
     * @param homeMenuImageId  그림 id
     * @param requestedVersion 요청에 실려 온 버전(내용 해시 앞자리). 없으면 null
     * @return 그림. 해당 id 가 없으면 빈 Optional
     */
    @Transactional(readOnly = true)
    public Optional<HomeMenuImageContent> getImage(Long homeMenuImageId, String requestedVersion) {
        CachedImage cached = cacheByImageId.get(homeMenuImageId);
        if (cached != null && cached.isUsableAt(Instant.now(), requestedVersion)) {
            return Optional.of(cached.content());
        }

        Optional<HomeMenuImage> loaded = homeMenuImageRepository.findById(homeMenuImageId);
        if (loaded.isEmpty()) {
            return Optional.empty();
        }

        HomeMenuImage image = loaded.get();
        HomeMenuImageContent content = new HomeMenuImageContent(
                image.getImageBytes(),
                image.getContentType(),
                image.getContentHash());

        if (cacheByImageId.size() >= MAXIMUM_CACHE_ENTRY_COUNT) {
            cacheByImageId.clear();
        }
        cacheByImageId.put(homeMenuImageId, new CachedImage(Instant.now().plus(CACHE_TIME_TO_LIVE), content));
        return Optional.of(content);
    }

    /**
     * 서빙에 필요한 최소 조각.
     *
     * @param imageBytes  원본 바이트
     * @param contentType 응답 Content-Type
     * @param contentHash 내용 SHA-256 hex. ETag 와 버전 대조에 쓴다
     */
    public record HomeMenuImageContent(byte[] imageBytes, String contentType, String contentHash) {

        /** 요청에 실려 온 버전이 이 내용의 해시에서 나온 값인지. 버전이 없으면 대조하지 않는다. */
        public boolean matchesVersion(String requestedVersion) {
            return requestedVersion == null || contentHash.startsWith(requestedVersion);
        }
    }

    private record CachedImage(Instant expiresAt, HomeMenuImageContent content) {

        /** TTL 이 남아 있고, 요청한 버전이 캐시된 내용과 같을 때만 캐시를 쓴다. */
        boolean isUsableAt(Instant now, String requestedVersion) {
            return expiresAt.isAfter(now) && content.matchesVersion(requestedVersion);
        }
    }
}
