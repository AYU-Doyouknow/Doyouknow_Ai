package com.ayu.doyouknowai.domain.notice.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "notice")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@ToString
public class Notice {

    @Id
    private Long id;

    @Column(name = "notice_title")
    private String noticeTitle;

    @Column(name = "notice_writer")
    private String noticeWriter;

    @Column(name = "notice_date")
    private String noticeDate;

    @Column(name = "notice_category")
    private String noticeCategory;

    @Column(name = "notice_download_link", columnDefinition = "LONGTEXT")
    private String noticeDownloadLink;

    @Column(name = "notice_download_title", columnDefinition = "LONGTEXT")
    private String noticeDownloadTitle;

    @Column(name = "notice_body", columnDefinition = "LONGTEXT")
    private String noticeBody;

    @Column(name = "notice_url", columnDefinition = "LONGTEXT")
    private String noticeUrl;
}

