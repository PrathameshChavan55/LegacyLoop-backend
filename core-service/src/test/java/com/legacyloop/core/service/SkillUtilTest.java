package com.legacyloop.core.service;

import com.legacyloop.core.util.SkillUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SkillUtilTest {

    @Test
    @DisplayName("a CSV column becomes a trimmed, de-duplicated list")
    void parsesCsv() {
        assertThat(SkillUtil.toList(" Java , Spring Boot ,Java, ,React"))
                .containsExactly("Java", "Spring Boot", "React");
    }

    @Test
    void handlesNullAndBlank() {
        assertThat(SkillUtil.toList(null)).isEmpty();
        assertThat(SkillUtil.toList("   ")).isEmpty();
        assertThat(SkillUtil.toCsv(null)).isEmpty();
        assertThat(SkillUtil.toCsv(List.of())).isEmpty();
    }

    @Test
    @DisplayName("round-tripping a list through CSV preserves it")
    void roundTrips() {
        List<String> skills = List.of("Java", "Docker", "Kubernetes");
        assertThat(SkillUtil.toList(SkillUtil.toCsv(skills))).isEqualTo(skills);
    }

    @Test
    @DisplayName("the tag list is capped so one job cannot carry 500 skills")
    void capsTagCount() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            builder.append("skill").append(i).append(',');
        }
        assertThat(SkillUtil.toList(builder.toString())).hasSize(30);
    }
}
