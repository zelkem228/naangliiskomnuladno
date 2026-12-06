package checkers.rules;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Фабрика наборов правил по имени (паттерн «Фабрика»). Имя хранится в сохранённой партии,
 * а при загрузке по нему восстанавливаются правила.
 */
public final class RuleSets {
    private static final Map<String, Supplier<RuleSet>> REGISTRY = new LinkedHashMap<>();

    static {
        REGISTRY.put("russian", RussianRules::new);
        REGISTRY.put("international", InternationalRules::new);
    }

    private RuleSets() {
    }

    /**
     * Новый набор правил.
     *
     * @param name имя правил, например {@code russian}
     * @return новый набор правил
     * @throws IllegalArgumentException если такого набора нет
     */
    public static RuleSet byName(String name) {
        Supplier<RuleSet> factory = name == null ? null : REGISTRY.get(name.toLowerCase(Locale.ROOT));
        if (factory == null) {
            throw new IllegalArgumentException("Неизвестные правила: " + name + ", доступны: " + names());
        }
        return factory.get();
    }

    /**
     * Имена всех известных правил.
     *
     * @return имена всех известных правил
     */
    public static Set<String> names() {
        return Collections.unmodifiableSet(REGISTRY.keySet());
    }
}
