package com.storysignal.generation;

import com.storysignal.persistence.BaseEntity;
import com.storysignal.story.Story;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "generated_content")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GeneratedContent extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "story_id", nullable = false)
    private Story story;

    @Column(nullable = false)
    private String platform;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(columnDefinition = "text")
    private String body;

    @Column(nullable = false)
    private String status;

    public GeneratedContent(Story story, String platform, String contentType, String body, String status) {
        this.story = story;
        this.platform = platform;
        this.contentType = contentType;
        this.body = body;
        this.status = status;
    }
}
