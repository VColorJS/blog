package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.entity.Tag;
import com.example.blog.vo.TagVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface TagMapper extends BaseMapper<Tag> {

    @Select("SELECT t.id, t.name, t.slug, COUNT(a.id) AS articleCount"
            + " FROM tag t"
            + " LEFT JOIN article_tag at ON at.tag_id = t.id"
            + " LEFT JOIN article a ON a.id = at.article_id"
            + "   AND ( (a.status = 'PUBLISHED' AND (a.publish_at IS NULL OR a.publish_at <= UTC_TIMESTAMP()))"
            + "      OR (a.status = 'SCHEDULED' AND a.publish_at IS NOT NULL AND a.publish_at <= UTC_TIMESTAMP()) )"
            + " GROUP BY t.id, t.name, t.slug"
            + " ORDER BY articleCount DESC, t.id ASC")
    List<TagVO> selectAllWithCounts();

    @Select("SELECT * FROM tag WHERE name = #{name} LIMIT 1")
    Tag findByName(@Param("name") String name);

    @Select("SELECT * FROM tag WHERE slug = #{slug} LIMIT 1")
    Tag findBySlug(@Param("slug") String slug);
}
