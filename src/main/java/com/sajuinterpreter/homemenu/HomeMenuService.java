package com.sajuinterpreter.homemenu;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sajuinterpreter.birthmatch.BirthMatchHomeQuery;
import com.sajuinterpreter.interpretation.catalog.HomeMenuCatalogQuery;

import lombok.RequiredArgsConstructor;

/**
 * 홈 메뉴 오버레이 조회 서비스.
 *
 * <p>메뉴 구성은 작지만 연도 궁합의 실시간 접수 상태도 함께 반환한다. 인프로세스 캐시와
 * HTTP 캐시는 사용하지 않아 자동 중단·재개가 다음 조회에 바로 반영된다.
 *
 * <p>타일 그림(V144)은 메타데이터만 함께 읽는다. 바이트는 이미지 서빙 경로에서만 읽으므로
 * 이 캐시에는 URL 문자열과 렌더 방식만 들어간다.
 */
/*
 * 인프로세스 캐시 제거(2026-08-02).
 *
 * 원래는 결과를 5분간 메모리에 들고 있었다. 그런데 홈 구성을 바꾸는 어드민 백엔드는
 * 별도 프로세스이고 DB 에 직접 쓴다. 즉 이 프로세스는 값이 바뀐 사실을 알 방법이 없었고,
 * 무효화 경로도 없었다. 결과적으로 어드민에서 홈 타일을 바꿔도 최대 5분간 옛 화면이 나갔다.
 * 브라우저 캐시를 지워도 소용없었다 - 캐시가 서버 메모리에 있었기 때문이다.
 * (캐시는 어드민 편집 기능을 만든 커밋 1645dad 에서 함께 들어왔다. 즉 편집 기능과
 *  그 편집을 안 보이게 만드는 캐시가 같은 커밋에 들어간 것이다.)
 *
 * 무효화 API 를 새로 놓는 대신 캐시를 걷어냈다. 근거는 비용이다.
 *   - 이 조회는 home_menu_entry 와 home_menu_image 전건 두 번이고 각 10행 미만이다.
 *     Postgres 가 shared_buffers 에 상주시키므로 디스크 I/O 가 없고 0.1~0.5ms 로 끝난다.
 *   - DAU 1,000 명이 하루 10 번 홈에 들어와도 초당 0.23 쿼리다. 피크가 평균의 20 배여도 4.6 이다.
 *   - 무효화 API 는 서비스 간 배선을 새로 깔면서 replicas 를 2 로 늘리는 순간 다시 깨진다
 *     (호출이 파드 하나에만 닿는다). 캐시가 없으면 그 문제 자체가 없다.
 *
 * 이 조회가 실제로 느려지는 날이 오면, 그때는 TTL 이 아니라 무효화가 가능한 캐시를 놓을 것.
 */
@Service
@RequiredArgsConstructor
public class HomeMenuService {

    private final HomeMenuEntryRepository homeMenuEntryRepository;
    private final HomeMenuImageRepository homeMenuImageRepository;
    private final HomeMenuCatalogQuery catalogQuery;
    private final BirthMatchHomeQuery birthMatchHomeQuery;

    @Transactional(readOnly = true)
    public long requireTargetProductId(String menuKey) {
        return findTargetProductId(menuKey)
                .orElseThrow(() -> new IllegalStateException(menuKey + " 홈 상품 연결을 찾을 수 없습니다"));
    }

    @Transactional(readOnly = true)
    public Optional<Long> findTargetProductId(String menuKey) {
        if (menuKey == null || menuKey.isBlank()) return Optional.empty();
        return homeMenuEntryRepository.findByMenuKey(menuKey).map(HomeMenuEntry::getTargetProductId);
    }

    /**
     * 노출 활성 메뉴를 sort_order 오름차순으로 돌려준다.
     *
     * <p>비어 있어도 예외로 막지 않는다. 프론트는 빈 응답이면 번들에 내장된 기본 타일
     * 정의로 그대로 동작하도록 설계돼 있어(fallback), 메뉴 미구성이 화면 장애로 번질 이유가 없다.
     */
    @Transactional(readOnly = true)
    public List<HomeMenuItemView> getEnabledMenu() {
        // 그림은 등록된 타일에만 있으므로 전건을 읽어 타일 id 로 색인해 둔다(타일 수가 소수).
        Map<Long, HomeMenuImageMetaView> imageMetaByEntryId = homeMenuImageRepository.findAllMeta()
                .stream()
                .collect(Collectors.toMap(HomeMenuImageMetaView::homeMenuEntryId, Function.identity()));

        List<HomeMenuEntry> entries = homeMenuEntryRepository
                .findAll(Sort.by(Sort.Direction.ASC, "sortOrder"))
                .stream()
                .filter(HomeMenuEntry::isEnabled)
                .toList();

        Map<Long, HomeMenuCatalogQuery.ProductPrice> pricesByProductId = catalogQuery.findSellablePrices(entries.stream()
                .map(HomeMenuEntry::getTargetProductId).filter(java.util.Objects::nonNull).toList());
        BirthMatchHomeQuery.HomeState birthMatchState = entries.stream()
                .anyMatch(entry -> "birthMatch".equals(entry.getMenuKey()))
                ? birthMatchHomeQuery.find()
                : null;

        List<HomeMenuItemView> items = entries.stream()
                .map(entry -> {
                    // 상품 연결이 없는 일반 서비스 타일도 함께 들어온다. catalogQuery 의 반환 Map 은
                    // Map.copyOf 로 만든 불변 Map 이라 get(null) 자체가 NPE를 내므로, 상품 타일만
                    // 가격을 조회한다. 일반 타일 하나 때문에 공개 홈 메뉴 전체가 500이 되면 안 된다.
                    Long targetProductId = entry.getTargetProductId();
                    HomeMenuCatalogQuery.ProductPrice basePrice = targetProductId == null
                            ? null
                            : pricesByProductId.get(targetProductId);
                    if ("birthMatch".equals(entry.getMenuKey())) {
                        boolean paused = birthMatchState == null
                                || !"ACTIVE".equals(birthMatchState.saleStatus())
                                || birthMatchState.intakePaused();
                        return HomeMenuItemView.from(
                                entry, imageMetaByEntryId.get(entry.getHomeMenuEntryId()),
                                birthMatchState == null ? null : birthMatchState.cash(),
                                birthMatchState == null ? null : birthMatchState.point(),
                                birthMatchState == null ? null : birthMatchState.cash(),
                                birthMatchState == null ? null : birthMatchState.point(),
                                paused ? "TEMPORARILY_PAUSED" : "AVAILABLE",
                                paused ? pauseMessage(birthMatchState) : null,
                                birthMatchState == null ? null : birthMatchState.estimatedWaitMinutes());
                    }
                    // 기본가(정가): 상품 가격, 없으면 활성 통변 균일가(레거시 폴백).
                    // 최종 판매가: 타일 판매가(V240)가 있으면 그 값이 기본가를 화폐별로 덮어쓴다.
                    // 한 화폐만 타일가를 걸어도 나머지 화폐는 기본가로 팔린다.
                    HomeMenuCatalogQuery.ProductPrice salePrice = basePrice == null
                            ? null
                            : new HomeMenuCatalogQuery.ProductPrice(
                                    entry.getSalePriceCash() != null
                                            ? entry.getSalePriceCash() : basePrice.cash(),
                                    entry.getSalePricePoint() != null
                                            ? entry.getSalePricePoint() : basePrice.point());
                    return HomeMenuItemView.from(
                            entry,
                            imageMetaByEntryId.get(entry.getHomeMenuEntryId()),
                            salePrice == null ? null : salePrice.cash(),
                            salePrice == null ? null : salePrice.point(),
                            basePrice == null ? null : basePrice.cash(),
                            basePrice == null ? null : basePrice.point(),
                            "AVAILABLE", null, null);
                })
                .toList();

        return items;
    }

    private String pauseMessage(BirthMatchHomeQuery.HomeState state) {
        if (state != null && state.intakePaused()
                && state.pauseMessage() != null && !state.pauseMessage().isBlank()) {
            return state.pauseMessage();
        }
        return state != null && state.intakePaused()
                ? "현재 이용자가 많아 잠시 준비 중이에요."
                : "지금은 잠시 준비 중이에요.";
    }

}
