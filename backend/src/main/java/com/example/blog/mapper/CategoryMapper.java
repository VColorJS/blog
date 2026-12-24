package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.entity.Category;
import com.example.blog.vo.CategoryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    @Select("SELECT c.id, c.name, c.slug, COUNT(a.id) AS articleCount"
            + " FROM category c"
            + " LEFT JOIN article_category ac ON ac.category_id = c.id"
            + " LEFT JOIN article a ON a.id = ac.article_id"
            + "   AND ( (a.status = 'PUBLISHED' AND (a.publish_at IS NULL OR a.publish_at <= UTC_TIMESTAMP()))"
            + "      OR (a.status = 'SCHEDULED' AND a.publish_at IS NOT NULL AND a.publish_at <= UTC_TIMESTAMP()) )"
            + " GROUP BY c.id, c.name, c.slug"
            + " ORDER BY articleCount DESC, c.id ASC")
    List<CategoryVO> selectAllWithCounts();

    @Select("SELECT * FROM category WHERE name = #{name} LIMIT 1")
    Category findByName(@Param("name") String name);

    @Select("SELECT * FROM category WHERE slug = #{slug} LIMIT 1")
    Category findBySlug(@Param("slug") String slug);
}
