package com.example.blog.task;

import com.example.blog.mapper.ArticleMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ScheduledPublishTask {

    private static final Logger log = LoggerFactory.getLogger(ScheduledPublishTask.class);

    private final ArticleMapper articleMapper;

    public ScheduledPublishTask(ArticleMapper articleMapper) {
        this.articleMapper = articleMapper;
    }

    /**
     * Promote due scheduled articles. Public queries also apply a lazy visibility check,
     * so an article still becomes visible on time even if this task never runs.
     */
    @Scheduled(fixedDelay = 30_000, initialDelay = 10_000)
    public void publishDue() {
        try {
            int updated = articleMapper.publishDue();
            if (updated > 0) {
                log.info("Published {} scheduled article(s)", updated);
            }
        } catch (Exception e) {
            log.warn("Scheduled publish failed: {}", e.getMessage());
        }
    }
}
