package com.storysignal.generation;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GeneratedContentRepository extends JpaRepository<GeneratedContent, UUID> {

    List<GeneratedContent> findByStoryId(UUID storyId);
}
