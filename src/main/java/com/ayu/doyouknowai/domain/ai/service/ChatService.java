package com.ayu.doyouknowai.domain.ai.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private static final int MAX_CONTEXT_LENGTH = 4000; // LLM safe limit

    private final ChatModel chatModel;
    private final VectorStore vectorStore;

    public String chat(String message) {

        log.info(">>> ChatService.chat() called. message={}", message.trim());

        List<Document> docs;

        try {
            docs = vectorStore.similaritySearch(message);
        } catch (Exception e) {
            log.error("VectorStore 검색 중 오류 발생", e);
            return "죄송합니다. AI 검색 중 오류가 발생했습니다.";
        }

        if (docs.isEmpty()) {
            log.warn("RAG 검색 결과 없음 → 기본 응답 반환");
            return "죄송합니다, 해당 내용에 대한 정보가 없습니다.";
        }

        logRetrievedDocuments(docs);

        String context = buildContext(docs);

        // 2. System Prompt 구성
        String systemText = """
                당신은 '두유노(DoYouKnow)' 서비스의 AI 챗봇입니다.
                모든 답변은 반드시 한국어로 작성해야 합니다.
                
                아래의 [Context]는 안양대학교 공지 및 학교소식 기반으로 생성된 정보입니다.
                사용자의 질문에 대해 [Context] 안에서만 답변하세요.

                만약 [Context] 안에 관련 내용이 없다면:
                → "죄송합니다, 해당 내용에 대한 정보가 없습니다." 라고 답변하세요.
                
                근데 비슷한 내용이 있으면 비슷한 내용이라도 전달해주세요.

                [Context]
                {context}
                """;

        SystemPromptTemplate systemPromptTemplate = new SystemPromptTemplate(systemText);
        Message systemMessage = systemPromptTemplate.createMessage(Map.of("context", context));
        Message userMessage = new UserMessage(message);

        Prompt prompt = new Prompt(List.of(systemMessage, userMessage));

        String output;
        try {
            output = chatModel.call(prompt).getResult().getOutput().getText();
        } catch (Exception e) {
            log.error("LLM 호출 중 오류 발생", e);
            return "현재 AI 응답 처리 중 문제가 발생했습니다. 잠시 후 다시 시도해주세요.";
        }

        log.info("LLM 응답: {}", output);
        return output;
    }

    /**
     * RAG 검색 로그
     */
    private void logRetrievedDocuments(List<Document> docs) {
        log.info("===== RAG 검색 결과 ({}개) =====", docs.size());

        for (int i = 0; i < docs.size(); i++) {
            Document d = docs.get(i);
            String content = d.getText();

            String snippet = content == null ? "" :
                    (content.length() > 200 ? content.substring(0, 200) + "..." : content);

            log.info("#{} ------------------------", i + 1);
            log.info("title = {}", d.getMetadata().get("title"));
            log.info("type  = {}", d.getMetadata().get("type"));
            log.info("url   = {}", d.getMetadata().get("url"));
            log.info("date  = {}", d.getMetadata().get("date"));
            log.info("snippet = {}", snippet);
        }
    }

    /**
     * LLM이 이해하기 좋은 컨텍스트 생성
     */
    private String buildContext(List<Document> docs) {
        String context = docs.stream()
                .map(d -> """
                        제목: %s
                        출처: %s
                        URL: %s
                        날짜: %s
                        내용:
                        %s
                        """.formatted(
                        d.getMetadata().getOrDefault("title", "제목 없음"),
                        d.getMetadata().getOrDefault("type", "unknown"),
                        d.getMetadata().getOrDefault("url", "없음"),
                        d.getMetadata().getOrDefault("date", "없음"),
                        d.getText()
                ))
                .collect(Collectors.joining("\n\n---\n\n"));

        // LLM이 너무 길면 에러 → truncate
        if (context.length() > MAX_CONTEXT_LENGTH) {
            log.warn("Context too long ({} chars). Truncating to {} chars",
                    context.length(), MAX_CONTEXT_LENGTH);
            return context.substring(0, MAX_CONTEXT_LENGTH);
        }

        return context;
    }
}
