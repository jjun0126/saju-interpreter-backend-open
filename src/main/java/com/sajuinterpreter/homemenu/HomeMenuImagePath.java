package com.sajuinterpreter.homemenu;

/**
 * 홈 타일 그림의 공개 URL 경로 조립기.
 *
 * <p>경로 형식을 한 곳에만 둔다. 목록 응답(HomeMenuItemView)과 서빙 컨트롤러가 같은 형식을
 * 각자 문자열로 들고 있으면, 한쪽만 바뀌었을 때 그림이 통째로 404 가 된다.
 *
 * <p>버전 파라미터(?v=)에 내용 해시를 싣는 이유: 같은 그림 id 에 새 그림을 덮어써도 URL 이
 * 달라져야 브라우저와 중간 캐시가 새 그림을 가져온다. 이 값이 없으면 운영자가 그림을 바꿔도
 * 이미 캐시된 사용자에게는 1년 동안 옛 그림이 보인다.
 */
public final class HomeMenuImagePath {

    /** 이미지 서빙 엔드포인트의 경로 접두사. SecurityConfig 의 permitAll 대상과 같아야 한다. */
    public static final String IMAGE_PATH_PREFIX = "/api/home-menu/images/";

    /** 캐시 무효화용 버전 쿼리 파라미터 이름. */
    public static final String VERSION_PARAMETER_NAME = "v";

    private HomeMenuImagePath() {
    }

    /**
     * 그림 메타데이터로 공개 상대 경로를 만든다.
     *
     * @param imageMeta 그림 메타데이터(id + 내용 해시)
     * @return 예: /api/home-menu/images/3?v=9f2c1ab04d7e
     */
    public static String of(HomeMenuImageMetaView imageMeta) {
        return IMAGE_PATH_PREFIX + imageMeta.homeMenuImageId()
                + "?" + VERSION_PARAMETER_NAME + "=" + imageMeta.shortVersion();
    }
}
