package com.ayu.doyouknowai.domain.ai.controller;

import com.ayu.doyouknowai.domain.ai.service.NewsEmbeddingService;
import com.ayu.doyouknowai.domain.ai.service.NoticeEmbeddingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/embedding")
public class EmbeddingController {

    private final NoticeEmbeddingService noticeEmbeddingService;
    private final NewsEmbeddingService newsEmbeddingService;

    @PostMapping("/notice")
    public String embedNotice() {
        noticeEmbeddingService.embedAllNotice();
        return "Notice embedding completed";
    }

    @PostMapping("/news")
    public String embedNews() {
        newsEmbeddingService.embedAllNews();
        return "News embedding completed";
    }

    @PostMapping("/all")
    public String embedAll() {
        noticeEmbeddingService.embedAllNotice();
        newsEmbeddingService.embedAllNews();
        return "All embedding completed";
    }
}
