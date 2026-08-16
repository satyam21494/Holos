package com.holos.knowledgebase;

/** Where a {@link KnowledgeBase}'s content comes from. Ingestion for each is separate, later work. */
public enum KnowledgeBaseSourceType {
    URL,
    SITE_CRAWL,
    PDF,
    DOCX,
    TEXT
}
