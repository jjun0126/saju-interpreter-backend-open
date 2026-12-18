package com.sajuinterpreter.homemenu;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HomeMenuQueryService {
    private final HomeMenuEntryRepository repository;
    public Optional<HomeMenuEntry> findById(Long id) { return repository.findById(id); }
    public Optional<HomeMenuEntry> findUniqueEnabledForProduct(Long productId) {
        var entries = repository.findTop2ByTargetProductIdAndIsEnabledTrueOrderBySortOrderAscHomeMenuEntryIdAsc(productId);
        return entries.size() == 1 ? Optional.of(entries.getFirst()) : Optional.empty();
    }
    public Optional<HomeMenuEntry> findByKey(String key) { return repository.findByMenuKey(key); }
}
