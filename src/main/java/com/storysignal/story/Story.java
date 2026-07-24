package com.storysignal.story;

import com.storysignal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "stories")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Story extends BaseEntity {

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "text")
    private String summary;

    @Column(nullable = false)
    private String status;

    @Column(name = "viral_score")
    private Double viralScore;

    public Story(String title, String summary, String status, Double viralScore) {
        this.title = title;
        this.summary = summary;
        this.status = status;
        this.viralScore = viralScore;
    }
}
