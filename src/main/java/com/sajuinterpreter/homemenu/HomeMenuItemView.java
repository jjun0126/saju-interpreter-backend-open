package com.sajuinterpreter.homemenu;

/**
 * 홈 메뉴 한 칸의 공개 응답 조각.
 *
 * <p>노출 여부는 서비스가 이미 걸러 활성 항목만 담으므로 응답에 넣지 않는다. 프론트는
 * menuKey 로 라우트/로그인 분기를 코드에서 결정하고, label/caption 이 있으면 기본값을
 * 덮어쓴다. targetProductId 는 사주 타일이 어떤 Product 로 진입할지에 쓴다.
 *
 * <p>그림은 imageUrl 이 있으면 그 이미지를, 없으면 프론트 코드의 도트 씬을 그린다(V144).
 *
 * @param imageUrl        타일 그림의 상대 경로. 그림 미등록이면 null. 프론트가 API base 를 앞에 붙인다.
 *                        경로에 내용 해시(?v=)가 실려 있어 그림을 바꾸면 URL 이 바뀐다(캐시 무효화).
 * @param imageRenderMode pixelated = 도트 그림(경계 보존), smooth = 일반 일러스트(보간). 그림 미등록이면 null.
 */
public record HomeMenuItemView(
        String menuKey,
        int sortOrder,
        String labelOverride,
        String captionOverride,
        Long targetProductId,
        String templateType,
        Boolean requiresLoginOverride,
        String imageUrl,
        String imageRenderMode,
        // 최종 판매가(타일 판매가가 있으면 그 값, 없으면 상품 기본가). 결제 요청도 이 타일 id 기준으로 검증된다.
        Integer productPriceCash,
        Integer productPricePoint,
        // 상품 기본가(정가). 최종가보다 크면 프론트가 할인 표시에 쓴다. 기본가가 곧 최종가면 같은 값이 실린다.
        Integer basePriceCash,
        Integer basePricePoint,
        // 결제 시 판매 출처 검증용 타일 id. 주문 요청에 그대로 실어 보낸다(V240).
        Long homeMenuEntryId,
        // 숨김과 별개인 일시 이용 상태. 준비중이어도 홈 타일은 목록에 남는다.
        String availability,
        String availabilityMessage,
        Integer estimatedWaitMinutes
) {
    /**
     * 타일 한 칸의 응답 조각을 만든다.
     *
     * @param entry     홈 타일 설정 행
     * @param imageMeta 이 타일에 등록된 그림 메타데이터. 없으면 null 을 넘긴다
     */
    public static HomeMenuItemView from(
            HomeMenuEntry entry,
            HomeMenuImageMetaView imageMeta,
            Integer priceCash,
            Integer pricePoint,
            Integer basePriceCash,
            Integer basePricePoint,
            String availability,
            String availabilityMessage,
            Integer estimatedWaitMinutes
    ) {
        return new HomeMenuItemView(
                entry.getMenuKey(),
                entry.getSortOrder(),
                entry.getLabelOverride(),
                entry.getCaptionOverride(),
                entry.getTargetProductId(),
                entry.getTemplateType(),
                entry.getRequiresLoginOverride(),
                imageMeta == null ? null : HomeMenuImagePath.of(imageMeta),
                imageMeta == null ? null : imageMeta.renderMode(),
                priceCash,
                pricePoint,
                basePriceCash,
                basePricePoint,
                entry.getHomeMenuEntryId(),
                availability,
                availabilityMessage,
                estimatedWaitMinutes
        );
    }
}
