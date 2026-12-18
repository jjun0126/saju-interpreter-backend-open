package com.sajuinterpreter.homemenu;

/**
 * 홈 타일 그림의 메타데이터만 담은 조각(바이트 제외).
 *
 * <p>홈 메뉴 목록 응답을 만들 때 필요한 것은 "이 타일에 그림이 있는가, 그 주소는 무엇인가"뿐이다.
 * 여기서 바이트까지 읽으면 홈 API 호출마다 수백 KB 를 DB 에서 끌어오게 되므로, 목록 경로는
 * 이 projection 만 읽고 실제 바이트는 이미지 서빙 경로에서만 읽는다.
 *
 * @param homeMenuEntryId 이 그림이 붙은 홈 타일 id
 * @param homeMenuImageId 그림 id. 공개 URL 경로에 들어간다
 * @param contentHash     내용 SHA-256 hex. 앞 12자를 URL 의 ?v= 값으로 쓴다
 * @param renderMode      pixelated / smooth
 */
public record HomeMenuImageMetaView(
        Long homeMenuEntryId,
        Long homeMenuImageId,
        String contentHash,
        String renderMode
) {
    /** 공개 URL 의 버전 파라미터 값. 해시 전체를 노출할 이유가 없어 앞 12자만 쓴다. */
    public String shortVersion() {
        return contentHash.length() <= 12 ? contentHash : contentHash.substring(0, 12);
    }
}
