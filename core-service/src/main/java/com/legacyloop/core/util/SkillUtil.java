package com.legacyloop.core.util;

import com.legacyloop.core.constant.CoreConstants;

import java.util.Arrays;
import java.util.List;

/** Skills are stored as a comma-separated column and exposed as a JSON array. */
public final class SkillUtil {

    private SkillUtil() {
    }

    public static List<String> toList(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(skill -> !skill.isEmpty())
                .distinct()
                .limit(CoreConstants.MAX_SKILL_TAGS)
                .toList();
    }

    public static String toCsv(List<String> skills) {
        if (skills == null || skills.isEmpty()) {
            return "";
        }
        return skills.stream()
                .map(String::trim)
                .filter(skill -> !skill.isEmpty())
                .distinct()
                .limit(CoreConstants.MAX_SKILL_TAGS)
                .reduce((a, b) -> a + "," + b)
                .orElse("");
    }
}
