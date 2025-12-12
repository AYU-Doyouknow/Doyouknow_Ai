package com.ayu.doyouknowai.domain.news.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "news")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
public class News {

    @Id
    private Long id;

    @Column(name = "news_title")
    private String newsTitle;

    @Column(name = "news_writer")
    private String newsWriter;

    @Column(name = "news_date")
    private String newsDate;

    @Column(name = "news_body", columnDefinition = "LONGTEXT")
    private String newsBody;

    @Column(name = "news_url", columnDefinition = "LONGTEXT")
    private String newsUrl;

    // news_download_link / news_download_title 쓰고 싶으면 필드 추가
}

