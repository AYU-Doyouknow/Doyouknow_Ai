package com.ayu.doyouknowai.domain.notice.repository;

import com.ayu.doyouknowai.domain.notice.domain.Notice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticeRepository extends JpaRepository<Notice, Long> {
}
