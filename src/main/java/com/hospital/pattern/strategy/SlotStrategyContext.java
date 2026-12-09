package com.hospital.pattern.strategy;

import com.hospital.pattern.singleton.HospitalSystemConfig;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Strategy deseninin Context sınıfı: İstenen veya aktif strateji anahtarına göre
 * uygun SlotGenerationStrategy implementasyonunu döndürür.
 */
@Component
public class SlotStrategyContext {

    private final Map<String, SlotGenerationStrategy> strategies = new LinkedHashMap<>();

    public SlotStrategyContext(List<SlotGenerationStrategy> strategyList) {
        for (SlotGenerationStrategy strategy : strategyList) {
            strategies.put(strategy.getStrategyKey().toUpperCase(), strategy);
        }
    }

    public SlotGenerationStrategy resolve(String requestedKey) {
        String key = (requestedKey != null && !requestedKey.isBlank())
                ? requestedKey.trim().toUpperCase()
                : HospitalSystemConfig.getInstance().getActiveSlotStrategyKey();
        return strategies.getOrDefault(key, strategies.get("STANDARD"));
    }

    public List<Map<String, String>> listAvailableStrategies() {
        return strategies.values().stream()
                .map(s -> Map.of("key", s.getStrategyKey(), "description", s.getDescription()))
                .toList();
    }
}
