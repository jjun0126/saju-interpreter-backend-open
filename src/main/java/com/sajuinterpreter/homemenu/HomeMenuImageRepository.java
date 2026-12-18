package com.sajuinterpreter.homemenu;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * 홈 타일 그림 조회 Repository(컨슈머는 읽기 전용).
 */
public interface HomeMenuImageRepository extends JpaRepository<HomeMenuImage, Long> {

    /**
     * 등록된 모든 그림의 메타데이터(바이트 제외).
     *
     * <p>목록 경로에서 BYTEA 를 끌어오지 않기 위해 constructor expression 으로 필요한 컬럼만
     * 뽑는다. 타일 수가 소수라 전건 조회로 충분하다.
     */
    @Query("""
            select new com.sajuinterpreter.homemenu.HomeMenuImageMetaView(
                image.homeMenuEntryId, image.homeMenuImageId, image.contentHash, image.renderMode)
            from HomeMenuImage image
            """)
    List<HomeMenuImageMetaView> findAllMeta();
}
