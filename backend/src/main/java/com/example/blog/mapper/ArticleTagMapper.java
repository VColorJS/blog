package com.example.blog.mapper;

import com.example.blog.vo.ArticleTagRow;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ArticleTagMapper {

    @Insert("INSERT IGNORE INTO article_tag(article_id, tag_id) VALUES(#{articleId}, #{tagId})")
    int insertIgnore(@Param("articleId") Long articleId, @Param("tagId") Long tagId);

    @Delete("DELETE FROM article_tag WHERE article_id = #{articleId}")
    int deleteByArticleId(@Param("articleId") Long articleId);

    @Delete("DELETE FROM article_tag WHERE tag_id = #{tagId}")
    int deleteByTagId(@Param("tagId") Long tagId);

    @Select("<script>"
            + "SELECT at.article_id AS articleId, t.id AS id, t.name AS name, t.slug AS slug"
            + " FROM article_tag at JOIN tag t ON t.id = at.tag_id"
            + " WHERE at.article_id IN"
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + " ORDER BY t.id ASC"
            + "</script>")
    List<ArticleTagRow> selectRowsByArticleIds(@Param("ids") List<Long> ids);
}
