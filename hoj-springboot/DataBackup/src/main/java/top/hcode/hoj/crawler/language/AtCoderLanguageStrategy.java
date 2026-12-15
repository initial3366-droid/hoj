package top.hcode.hoj.crawler.language;

import top.hcode.hoj.pojo.entity.problem.Language;
import top.hcode.hoj.pojo.bo.AtCoderLanguages;

import java.util.Collection;
import java.util.List;

/**
 * @Author: Himit_ZH
 * @Date: 2022/1/28 21:48
 * @Description:
 */
public class AtCoderLanguageStrategy extends LanguageStrategy {

    @Override
    public String getLanguageNameById(String id) {
        return null;
    }

    @Override
    public List<Language> buildLanguageListByIds(List<Language> allLanguageList, List<String> langIdList) {
        return null;
    }

    @Override
    public Collection<String> getLangList() {
        return AtCoderLanguages.ALL.keySet();
    }

    @Override
    public String getOJName() {
        return "AC";
    }

    @Override
    protected String getLangContentType(String name) {
        var language = AtCoderLanguages.ALL.get(name);
        return language == null ? null : language.contentType();
    }

    public static void main(String[] args) {
        var languages = new java.util.ArrayList<>(AtCoderLanguages.ALL.entrySet());
        languages.sort(java.util.Comparator.comparing(entry -> entry.getValue().id()));
        languages.forEach(entry -> printMapping("nameMapContestType", entry.getKey(), entry.getValue().contentType()));
        languages.forEach(entry -> printMapping("languageMap", entry.getKey(), entry.getValue().id()));
    }

    private static void printMapping(String map, String name, String value) {
        System.out.printf("%s.put(\"%s\", \"%s\");%n", map, name, value);
    }
}
