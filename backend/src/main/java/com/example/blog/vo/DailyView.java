package com.example.blog.vo;

import java.time.LocalDate;

public class DailyView {

    private LocalDate date;
    private Long views;

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Long getViews() {
        return views;
    }

    public void setViews(Long views) {
        this.views = views;
    }
}
