package com.example.stationski.registration.dto;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

/**
 * Créneau tel que renvoyé par course-service. Les propriétés non utilisées pour la logique
 * (moniteur, etc.) sont conservées telles quelles pour être renvoyées au frontend.
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class SlotView {
    private Long id;
    private CourseView course;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int maxCapacity;
    private String status;
    private final Map<String, Object> extra = new LinkedHashMap<>();

    @JsonAnySetter
    public void keep(String key, Object value) {
        extra.put(key, value);
    }

    @JsonAnyGetter
    public Map<String, Object> getExtra() {
        return extra;
    }

    @Getter
    @Setter
    public static class CourseView {
        private Long numCourse;
        private String typeCourse;
        private final Map<String, Object> extra = new LinkedHashMap<>();

        @JsonAnySetter
        public void keep(String key, Object value) {
            extra.put(key, value);
        }

        @JsonAnyGetter
        public Map<String, Object> getExtra() {
            return extra;
        }
    }
}
