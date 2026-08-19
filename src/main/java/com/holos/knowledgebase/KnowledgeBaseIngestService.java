package com.holos.knowledgebase;

import java.util.List;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

/**
 * Turns raw content into stored, embedded chunks: chunk, then call
 * {@link KnowledgeBaseService#addChunk} once per piece, matching the sequence that class's own
 * javadoc already names as the seam ingestion attaches to.
 *
 * <p>Two source types only. {@code TEXT} needs nothing beyond chunking. {@code URL} additionally
 * fetches through {@link SafeUrlFetcher} — the SSRF-guarded, single-page fetch — and extracts
 * visible text with Jsoup, which already excludes script/style content by treating those as data
 * nodes rather than text.
 *
 * <p>{@code SITE_CRAWL}, {@code PDF}, and {@code DOCX} are deliberately not handled here. A crawler
 * is meaningfully more than a single fetch — link discovery, bounded depth and page count, and
 * {@code robots.txt} — and PDF/DOCX each need their own parsing dependency (Apache PDFBox, Apache
 * POI). Each is separate, later work behind this same {@code ingestX} shape, not a gap papered over
 * by silently falling back to one of the two source types actually implemented.
 */
@Service
public class KnowledgeBaseIngestService {

    private final KnowledgeBaseService knowledgeBaseService;
    private final SafeUrlFetcher urlFetcher;
    private final TextChunker chunker;

    public KnowledgeBaseIngestService(
            KnowledgeBaseService knowledgeBaseService, SafeUrlFetcher urlFetcher, TextChunker chunker
    ) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.urlFetcher = urlFetcher;
        this.chunker = chunker;
    }

    public List<KnowledgeBaseChunk> ingestText(String tenantId, String knowledgeBaseId, String text, String sourceRef) {
        return storeChunks(tenantId, knowledgeBaseId, text, sourceRef);
    }

    public List<KnowledgeBaseChunk> ingestUrl(String tenantId, String knowledgeBaseId, String url) {
        String html = urlFetcher.fetch(url);
        String text = Jsoup.parse(html, url).text();
        return storeChunks(tenantId, knowledgeBaseId, text, url);
    }

    private List<KnowledgeBaseChunk> storeChunks(String tenantId, String knowledgeBaseId, String text, String sourceRef) {
        List<String> pieces = chunker.chunk(text);
        if (pieces.isEmpty()) {
            throw new IllegalArgumentException(
                    "Nothing to ingest — no content extracted" + (sourceRef == null ? "." : " from " + sourceRef + "."));
        }

        // syncChunks diffs against whatever is already stored — re-ingesting the same source is a
        // no-op for unchanged chunks, not a full re-embed, and content the source dropped since the
        // last ingest is removed rather than lingering forever. See its own javadoc.
        return knowledgeBaseService.syncChunks(tenantId, knowledgeBaseId, pieces, sourceRef);
    }
}
