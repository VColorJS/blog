package com.example.blog.mapper;

import com.example.blog.vo.ArticleCategoryRow;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ArticleCategoryMapper {

    @Insert("INSERT IGNORE INTO article_category(article_id, category_id) VALUES(#{articleId}, #{categoryId})")
    int insertIgnore(@Param("articleId") Long articleId, @Param("categoryId") Long categoryId);

    @Delete("DELETE FROM article_category WHERE article_id = #{articleId}")
    int deleteByArticleId(@Param("articleId") Long articleId);

    @Delete("DELETE FROM article_category WHERE category_id = #{categoryId}")
    int deleteByCategoryId(@Param("categoryId") Long categoryId);

    @Select("<script>"
            + "SELECT ac.article_id AS articleId, c.id AS id, c.name AS name, c.slug AS slug"
            + " FROM article_category ac JOIN category c ON c.id = ac.category_id"
            + " WHERE ac.article_id IN"
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + " ORDER BY c.id ASC"
            + "</script>")
    List<ArticleCategoryRow> selectRowsByArticleIds(@Param("ids") List<Long> ids);
}
