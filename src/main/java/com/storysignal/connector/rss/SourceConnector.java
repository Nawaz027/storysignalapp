package com.storysignal.connector.rss;

import com.storysignal.article.dto.ArticleDTO;
import java.util.List;

public interface SourceConnector {

    String getName();

    List<ArticleDTO> fetchLatest();
}
