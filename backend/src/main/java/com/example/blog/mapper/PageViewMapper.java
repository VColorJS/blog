package com.example.blog.mapper;

import com.example.blog.vo.DailyView;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface PageViewMapper {

    @Insert("INSERT INTO page_view(article_id, view_date, views) VALUES(#{articleId}, #{viewDate}, 1)"
            + " ON DUPLICATE KEY UPDATE views = views + 1")
    int upsert(@Param("articleId") Long articleId, @Param("viewDate") LocalDate viewDate);

    @Select("SELECT view_date AS date, SUM(views) AS views FROM page_view"
            + " WHERE view_date >= #{fromDate} GROUP BY view_date ORDER BY view_date ASC")
    List<DailyView> selectDailyViews(@Param("fromDate") LocalDate fromDate);
}
