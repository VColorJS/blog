package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    @Select("SELECT * FROM comment WHERE article_id = #{articleId} AND status = 'APPROVED' ORDER BY created_at ASC, id ASC")
    List<Comment> selectApprovedByArticle(@Param("articleId") Long articleId);

    @Select("<script>"
            + "SELECT c.*, a.title AS articleTitle, a.slug AS articleSlug"
            + " FROM comment c JOIN article a ON a.id = c.article_id"
            + "<where>"
            + "<if test=\"status != null and status != ''\">c.status = #{status}</if>"
            + "</where>"
            + " ORDER BY c.created_at DESC, c.id DESC"
            + " LIMIT #{offset}, #{size}"
            + "</script>")
    List<Comment> selectAdminList(@Param("offset") int offset,
                                  @Param("size") int size,
                                  @Param("status") String status);

    @Select("<script>"
            + "SELECT COUNT(*) FROM comment c"
            + "<where>"
            + "<if test=\"status != null and status != ''\">c.status = #{status}</if>"
            + "</where>"
            + "</script>")
    long countAdmin(@Param("status") String status);

    @Select("SELECT COUNT(*) FROM comment WHERE status = #{status}")
    long countByStatus(@Param("status") String status);

    @Update("UPDATE comment SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
