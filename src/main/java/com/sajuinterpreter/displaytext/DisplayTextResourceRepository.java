package com.sajuinterpreter.displaytext;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * 표시 문구 리포지토리.
 *
 * <p>고객 경로(DisplayTextService)는 카탈로그 단위 일괄 조회만 한다.
 * 쓰기는 Flyway seed(초기 데이터)와 어드민 편집 경로(DisplayTextAdminService, 2026-08-05)가 담당한다.
 * "향후 어드민 백엔드가 담당한다"고 적어 두었던 그 향후가 이것이다.
 */
public interface DisplayTextResourceRepository extends JpaRepository<DisplayTextResource, Long> {

    List<DisplayTextResource> findAllByCatalogKeyAndLocale(String catalogKey, String locale);

    // ---------------------------------------------------------------- 어드민 편집 경로 전용

    /** 카탈로그 한 벌 전체(모든 locale). 문구 관리 화면의 표가 쓴다. */
    List<DisplayTextResource> findAllByCatalogKeyOrderByEntryKeyAscPartKeyAscLocaleAsc(String catalogKey);

    /** upsert 대상 단건 조회. 유니크 제약(catalog, entry, part, locale)과 같은 조합이다. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<DisplayTextResource> findByCatalogKeyAndEntryKeyAndPartKeyAndLocale(
            String catalogKey, String entryKey, String partKey, String locale);

    /** 존재하는 카탈로그 목록과 행 수. 화면의 카탈로그 선택 상자가 쓴다. */
    @Query("select r.catalogKey as catalogKey, count(r) as rowCount from DisplayTextResource r"
            + " group by r.catalogKey order by r.catalogKey")
    List<CatalogSummary> findCatalogSummaries();

    /** findCatalogSummaries 의 행 모양. */
    interface CatalogSummary {
        String getCatalogKey();

        long getRowCount();
    }
}
