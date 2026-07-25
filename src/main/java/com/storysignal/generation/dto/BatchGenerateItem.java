package com.storysignal.generation.dto;

import java.util.UUID;

public record BatchGenerateItem(UUID articleId, String fullContent) {
}
