package com.storysignal.article.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.storysignal.AbstractIntegrationTest;
import com.storysignal.article.entity.Article;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ArticleRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private ArticleRepository articleRepository;

    @Test
    void savesAndFindsArticleByUrl() {
        Article article = new Article(
                "Title", "content body", "summary", "example-source",
                "https://example.com/story", "https://example.com/image.png", Instant.now());

        articleRepository.saveAndFlush(article);

        Optional<Article> found = articleRepository.findByUrl("https://example.com/story");

        assertThat(found).isPresent();
        assertThat(found.get().getTitle()).isEqualTo("Title");
        assertThat(found.get().getId()).isNotNull();
        assertThat(found.get().getCreatedAt()).isNotNull();
        assertThat(found.get().getUpdatedAt()).isNotNull();
    }
}
