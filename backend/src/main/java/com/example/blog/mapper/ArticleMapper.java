package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.entity.Article;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ArticleMapper extends BaseMapper<Article> {

    /** Visibility predicate for use inside &lt;script&gt; annotations (XML-escaped). */
    String VISIBLE = "( (a.status = 'PUBLISHED' AND (a.publish_at IS NULL OR a.publish_at &lt;= UTC_TIMESTAMP()))"
            + " OR (a.status = 'SCHEDULED' AND a.publish_at IS NOT NULL AND a.publish_at &lt;= UTC_TIMESTAMP()) )";

    /** Visibility predicate for plain (non-script) annotations. */
    String VISIBLE_SQL = "( (a.status = 'PUBLISHED' AND (a.publish_at IS NULL OR a.publish_at <= UTC_TIMESTAMP()))"
            + " OR (a.status = 'SCHEDULED' AND a.publish_at IS NOT NULL AND a.publish_at <= UTC_TIMESTAMP()) )";

    @Select("<script>"
            + "SELECT a.* FROM article a WHERE " + VISIBLE
            + "<if test=\"tag != null and tag != ''\"> AND EXISTS (SELECT 1 FROM article_tag at2 JOIN tag t2 ON t2.id = at2.tag_id WHERE at2.article_id = a.id AND t2.slug = #{tag})</if>"
            + "<if test=\"category != null and category != ''\"> AND EXISTS (SELECT 1 FROM article_category ac2 JOIN category c2 ON c2.id = ac2.category_id WHERE ac2.article_id = a.id AND c2.slug = #{category})</if>"
            + "<if test=\"q != null and q != ''\"> AND (a.title LIKE CONCAT('%', #{q}, '%') OR a.content LIKE CONCAT('%', #{q}, '%'))</if>"
            + " ORDER BY COALESCE(a.publish_at, a.created_at) DESC, a.id DESC"
            + " LIMIT #{offset}, #{size}"
            + "</script>")
    List<Article> selectPublicList(@Param("offset") int offset,
                                   @Param("size") int size,
                                   @Param("tag") String tag,
                                   @Param("category") String category,
                                   @Param("q") String q);

    @Select("<script>"
            + "SELECT COUNT(*) FROM article a WHERE " + VISIBLE
            + "<if test=\"tag != null and tag != ''\"> AND EXISTS (SELECT 1 FROM article_tag at2 JOIN tag t2 ON t2.id = at2.tag_id WHERE at2.article_id = a.id AND t2.slug = #{tag})</if>"
            + "<if test=\"category != null and category != ''\"> AND EXISTS (SELECT 1 FROM article_category ac2 JOIN category c2 ON c2.id = ac2.category_id WHERE ac2.article_id = a.id AND c2.slug = #{category})</if>"
            + "<if test=\"q != null and q != ''\"> AND (a.title LIKE CONCAT('%', #{q}, '%') OR a.content LIKE CONCAT('%', #{q}, '%'))</if>"
            + "</script>")
    long countPublic(@Param("tag") String tag,
                     @Param("category") String category,
                     @Param("q") String q);

    @Select("<script>"
            + "SELECT a.* FROM article a WHERE " + VISIBLE
            + " AND MATCH(a.title, a.content) AGAINST (#{q} IN NATURAL LANGUAGE MODE)"
            + " ORDER BY MATCH(a.title, a.content) AGAINST (#{q} IN NATURAL LANGUAGE MODE) DESC, a.id DESC"
            + " LIMIT #{offset}, #{size}"
            + "</script>")
    List<Article> searchPublic(@Param("q") String q, @Param("offset") int offset, @Param("size") int size);

    @Select("<script>"
            + "SELECT COUNT(*) FROM article a WHERE " + VISIBLE
            + " AND MATCH(a.title, a.content) AGAINST (#{q} IN NATURAL LANGUAGE MODE)"
            + "</script>")
    long countSearchPublic(@Param("q") String q);

    @Select("SELECT a.* FROM article a WHERE a.slug = #{slug} AND " + VISIBLE_SQL + " LIMIT 1")
    Article selectPublicBySlug(@Param("slug") String slug);

    @Select("SELECT COUNT(*) FROM article a WHERE a.id = #{id} AND " + VISIBLE_SQL)
    long countVisibleById(@Param("id") Long id);

    @Select("<script>"
            + "SELECT a.* FROM article a"
            + "<where>"
            + "<if test=\"status != null and status != ''\">a.status = #{status}</if>"
            + "<if test=\"q != null and q != ''\"> AND (a.title LIKE CONCAT('%', #{q}, '%') OR a.slug LIKE CONCAT('%', #{q}, '%'))</if>"
            + "</where>"
            + " ORDER BY a.updated_at DESC, a.id DESC"
            + " LIMIT #{offset}, #{size}"
            + "</script>")
    List<Article> selectAdminList(@Param("offset") int offset,
                                  @Param("size") int size,
                                  @Param("status") String status,
                                  @Param("q") String q);

    @Select("<script>"
            + "SELECT COUNT(*) FROM article a"
            + "<where>"
            + "<if test=\"status != null and status != ''\">a.status = #{status}</if>"
            + "<if test=\"q != null and q != ''\"> AND (a.title LIKE CONCAT('%', #{q}, '%') OR a.slug LIKE CONCAT('%', #{q}, '%'))</if>"
            + "</where>"
            + "</script>")
    long countAdmin(@Param("status") String status, @Param("q") String q);

    @Update("UPDATE article SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);

    @Update("UPDATE article SET status = 'PUBLISHED', updated_at = UTC_TIMESTAMP() "
            + "WHERE status = 'SCHEDULED' AND publish_at IS NOT NULL AND publish_at <= UTC_TIMESTAMP()")
    int publishDue();

    @Select("SELECT a.id, a.slug, a.title, a.view_count FROM article a WHERE " + VISIBLE_SQL
            + " ORDER BY a.view_count DESC, a.id DESC LIMIT #{limit}")
    List<Article> selectTopArticles(@Param("limit") int limit);

    @Select("SELECT COALESCE(SUM(view_count), 0) FROM article")
    long sumViewCount();

    @Select("SELECT COUNT(*) FROM article WHERE status = #{status}")
    long countByStatus(@Param("status") String status);
}
