package top.hcode.hoj.utils;

import top.hcode.hoj.pojo.entity.problem.Language;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public final class LanguageOrder {

    private static final Comparator<Language> DEFAULT_ORDER = Comparator
            .comparing(Language::getSeq, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Language::getId);

    private LanguageOrder() {
    }

    public static List<Language> forDisplay(Collection<Language> languages) {
        List<Language> ordered = languages.stream().sorted(DEFAULT_ORDER).collect(Collectors.toList());
        if (ordered.stream().noneMatch(LanguageOrder::isCpp20)) {
            return ordered;
        }

        List<Language> cpp23 = ordered.stream().filter(LanguageOrder::isCpp23)
                .sorted(Comparator.comparing(Language::getName)).collect(Collectors.toList());
        ordered.removeIf(LanguageOrder::isCpp23);
        for (int index = ordered.size() - 1; index >= 0; index--) {
            if (isCpp20(ordered.get(index))) {
                ordered.addAll(index + 1, cpp23);
                break;
            }
        }
        return ordered;
    }

    private static boolean isCpp20(Language language) {
        return "ME".equals(language.getOj())
                && ("C++ 20".equals(language.getName()) || "C++ 20 With O2".equals(language.getName()));
    }

    private static boolean isCpp23(Language language) {
        return "ME".equals(language.getOj())
                && ("C++23".equals(language.getName()) || "C++23 With O2".equals(language.getName()));
    }
}
