package com.ayu.doyouknowai.global.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

public class HtmlCleanerUtil {
    /**
     * HTML 문자열에서 모든 태그 제거하고 텍스트만 추출하는 메서드
     */
    public static String clean(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }

        // 1. Jsoup으로 HTML 파싱
        Document doc = Jsoup.parse(html);

        // 2. 불필요한 스크립트, 스타일 제거
        doc.select("script, style, img").remove();

        // 3. 텍스트만 추출
        String text = doc.text();

        // 4. 공백 정리
        text = text.replaceAll("\\s+", " ").trim();

        return text;
    }
}
