package com.ayu.doyouknowai.domain.ai.service;

import com.ayu.doyouknowai.domain.news.domain.News;
import com.ayu.doyouknowai.domain.news.repository.NewsRepository;
import com.ayu.doyouknowai.global.util.HtmlCleanerUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsEmbeddingService {

    private final NewsRepository newsRepository;   // MySQL
    private final VectorStore vectorStore;         // PGVECTOR

    private static final int BATCH_SIZE = 100;

    @Transactional("mysqlTransactionManager")
    public void embedAllNews() {

        List<News> newsList = newsRepository.findAll();
        log.info("뉴스 {}개 임베딩 시작", newsList.size());

        TokenTextSplitter splitter = new TokenTextSplitter(); // 기본 설정: 적당한 청크 크기

        List<Document> docs = newsList.stream()
                .flatMap(n -> {
                    String cleanContent = HtmlCleanerUtil.clean(safe(n.getNewsBody()));
                    String content = cleanContent.trim();

                    // 내용이 비어있으면 제목으로 대체
                    if (content.isEmpty()) {
                        content = safe(n.getNewsTitle());
                    }

                    // 여전히 비어있으면 스킵
                    if (content.isEmpty()) {
                        log.warn("뉴스 ID {}는 임베딩할 내용이 없어서 스킵됩니다", n.getId());
                        return java.util.stream.Stream.<Document>empty();
                    }

                    // ✅ 제목, 작성자, 날짜를 포함한 fullContent
                    String fullContent = String.format("""
                            제목: %s
                            작성자: %s
                            날짜: %s
                            
                            내용:
                            %s
                            """,
                            safe(n.getNewsTitle()),
                            safe(n.getNewsWriter()),
                            safe(n.getNewsDate()),
                            content
                    );

                    Map<String, Object> metadata = Map.of(
                            "id", String.valueOf(n.getId()),
                            "title", safe(n.getNewsTitle()),
                            "date", safe(n.getNewsDate()),
                            "writer", safe(n.getNewsWriter()),
                            "url", safe(n.getNewsUrl()),
                            "type", "news"
                    );

                    // 1개 문서를 만든 뒤 → Token 기준으로 여러 청크로 분할
                    Document baseDoc = new Document(fullContent, metadata);
                    List<Document> chunks = splitter.split(List.of(baseDoc));

                    log.debug("뉴스 ID {} → {}개 청크 생성", n.getId(), chunks.size());

                    return chunks.stream();
                })
                .toList();

        if (docs.isEmpty()) {
            log.warn("임베딩할 뉴스가 없습니다");
            return;
        }

        log.info("뉴스에서 생성된 전체 청크 수: {}", docs.size());

        // 🔥 OpenAI 오류 방지를 위해 100개씩 끊어서 임베딩
        int totalBatches = (docs.size() + BATCH_SIZE - 1) / BATCH_SIZE;
        for (int i = 0; i < docs.size(); i += BATCH_SIZE) {
            List<Document> batch = docs.subList(i, Math.min(i + BATCH_SIZE, docs.size()));
            log.info("뉴스 임베딩 배치 {}/{} ({}개)", (i / BATCH_SIZE) + 1, totalBatches, batch.size());
            vectorStore.add(batch);
        }

        log.info("뉴스 임베딩 완료 (총 청크 수: {})", docs.size());
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}