package com.storysignal.story;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoryArticleRepository extends JpaRepository<StoryArticle, UUID> {

    List<StoryArticle> findByStoryId(UUID storyId);
}
