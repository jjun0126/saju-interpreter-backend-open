package com.sajuinterpreter.homemenu;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 홈 메뉴 오버레이 조회 전용 리포지토리.
 *
 * <p>행 수가 아주 적어(현재 5행 수준) 정렬 조회는 서비스가 findAll(Sort) 로 받아 메모리에서
 * 필터한다. 쓰기는 Flyway 시드와 어드민 백엔드가 담당한다.
 */
public interface HomeMenuEntryRepository extends JpaRepository<HomeMenuEntry, Long> {

    Optional<HomeMenuEntry> findByMenuKey(String menuKey);

    java.util.List<HomeMenuEntry> findTop2ByTargetProductIdAndIsEnabledTrueOrderBySortOrderAscHomeMenuEntryIdAsc(Long productId);
}
