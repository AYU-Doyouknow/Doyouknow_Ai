package com.ayu.doyouknowai.domain.ai.service;

import com.ayu.doyouknowai.domain.notice.domain.Notice;
import com.ayu.doyouknowai.domain.notice.repository.NoticeRepository;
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
public class NoticeEmbeddingService {

    private final NoticeRepository noticeRepository;   // MySQL
    private final VectorStore vectorStore;             // PGVECTOR

    private static final int BATCH_SIZE = 100;

    @Transactional("mysqlTransactionManager")
    public void embedAllNotice() {

        List<Notice> notices = noticeRepository.findAll();
        log.info("공지 {}개 임베딩 시작", notices.size());

        TokenTextSplitter splitter = new TokenTextSplitter(); // 기본 설정 청킹

        List<Document> docs = notices.stream()
                .flatMap(n -> {
                    String cleanContent = HtmlCleanerUtil.clean(safe(n.getNoticeBody()));
                    String content = cleanContent.trim();

                    // 내용이 비어있으면 제목으로 대체
                    if (content.isEmpty()) {
                        content = safe(n.getNoticeTitle());
                    }

                    // 여전히 비어있으면 스킵
                    if (content.isEmpty()) {
                        log.warn("공지 ID {}는 임베딩할 내용이 없어서 스킵됩니다", n.getId());
                        return java.util.stream.Stream.<Document>empty();
                    }

                    // ✅ 카테고리, 제목, 작성자, 날짜를 포함한 fullContent
                    String fullContent = String.format("""
                            카테고리: %s
                            제목: %s
                            작성자: %s
                            날짜: %s
                            
                            내용:
                            %s
                            """,
                            safe(n.getNoticeCategory()),
                            safe(n.getNoticeTitle()),
                            safe(n.getNoticeWriter()),
                            safe(n.getNoticeDate()),
                            content
                    );

                    Map<String, Object> metadata = Map.of(
                            "id", String.valueOf(n.getId()),
                            "title", safe(n.getNoticeTitle()),
                            "date", safe(n.getNoticeDate()),
                            "writer", safe(n.getNoticeWriter()),
                            "category", safe(n.getNoticeCategory()),
                            "url", safe(n.getNoticeUrl()),
                            "type", "notice"
                    );

                    Document baseDoc = new Document(fullContent, metadata);
                    List<Document> chunks = splitter.split(List.of(baseDoc));

                    log.debug("공지 ID {} (카테고리: {}) → {}개 청크 생성", n.getId(), safe(n.getNoticeCategory()), chunks.size());

                    return chunks.stream();
                })
                .toList();

        if (docs.isEmpty()) {
            log.warn("임베딩할 공지가 없습니다");
            return;
        }

        log.info("공지에서 생성된 전체 청크 수: {}", docs.size());

        int totalBatches = (docs.size() + BATCH_SIZE - 1) / BATCH_SIZE;
        for (int i = 0; i < docs.size(); i += BATCH_SIZE) {
            List<Document> batch = docs.subList(i, Math.min(i + BATCH_SIZE, docs.size()));
            log.info("공지 임베딩 배치 {}/{} ({}개)", (i / BATCH_SIZE) + 1, totalBatches, batch.size());
            vectorStore.add(batch);
        }

        log.info("공지 임베딩 완료 (총 청크 수: {})", docs.size());
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}