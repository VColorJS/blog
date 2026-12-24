package com.example.blog.service;

import com.example.blog.common.BizException;
import com.example.blog.common.SlugUtil;
import com.example.blog.common.TimeUtil;
import com.example.blog.dto.TaxonomyRequest;
import com.example.blog.entity.Category;
import com.example.blog.entity.Tag;
import com.example.blog.mapper.ArticleCategoryMapper;
import com.example.blog.mapper.ArticleTagMapper;
import com.example.blog.mapper.CategoryMapper;
import com.example.blog.mapper.TagMapper;
import com.example.blog.vo.CategoryVO;
import com.example.blog.vo.TagVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

@Service
public class TaxonomyService {

    private final TagMapper tagMapper;
    private final CategoryMapper categoryMapper;
    private final ArticleTagMapper articleTagMapper;
    private final ArticleCategoryMapper articleCategoryMapper;

    public TaxonomyService(TagMapper tagMapper,
                           CategoryMapper categoryMapper,
                           ArticleTagMapper articleTagMapper,
                           ArticleCategoryMapper articleCategoryMapper) {
        this.tagMapper = tagMapper;
        this.categoryMapper = categoryMapper;
        this.articleTagMapper = articleTagMapper;
        this.articleCategoryMapper = articleCategoryMapper;
    }

    public List<TagVO> listTags() {
        return tagMapper.selectAllWithCounts();
    }

    public List<CategoryVO> listCategories() {
        return categoryMapper.selectAllWithCounts();
    }

    @Transactional
    public TagVO createTag(TaxonomyRequest req) {
        String name = req.name().trim();
        if (tagMapper.findByName(name) != null) {
            throw new BizException(409, "标签「" + name + "」已存在");
        }
        Tag tag = new Tag();
        tag.setName(name);
        tag.setSlug(uniqueTagSlug(req.slug() == null || req.slug().isBlank() ? SlugUtil.slugify(name) : SlugUtil.slugify(req.slug()), null));
        tag.setCreatedAt(TimeUtil.nowUtc());
        tagMapper.insert(tag);
        return toTagVO(tag);
    }

    @Transactional
    public TagVO updateTag(Long id, TaxonomyRequest req) {
        Tag tag = tagMapper.selectById(id);
        if (tag == null) {
            throw new BizException(404, "标签不存在");
        }
        String name = req.name().trim();
        Tag byName = tagMapper.findByName(name);
        if (byName != null && !byName.getId().equals(id)) {
            throw new BizException(409, "标签「" + name + "」已存在");
        }
        tag.setName(name);
        String base = req.slug() == null || req.slug().isBlank() ? SlugUtil.slugify(name) : SlugUtil.slugify(req.slug());
        tag.setSlug(uniqueTagSlug(base, id));
        tagMapper.updateById(tag);
        return toTagVO(tag);
    }

    @Transactional
    public void deleteTag(Long id) {
        if (tagMapper.selectById(id) == null) {
            throw new BizException(404, "标签不存在");
        }
        articleTagMapper.deleteByTagId(id);
        tagMapper.deleteById(id);
    }

    @Transactional
    public CategoryVO createCategory(TaxonomyRequest req) {
        String name = req.name().trim();
        if (categoryMapper.findByName(name) != null) {
            throw new BizException(409, "分类「" + name + "」已存在");
        }
        Category category = new Category();
        category.setName(name);
        category.setSlug(uniqueCategorySlug(req.slug() == null || req.slug().isBlank() ? SlugUtil.slugify(name) : SlugUtil.slugify(req.slug()), null));
        category.setCreatedAt(TimeUtil.nowUtc());
        categoryMapper.insert(category);
        return toCategoryVO(category);
    }

    @Transactional
    public CategoryVO updateCategory(Long id, TaxonomyRequest req) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BizException(404, "分类不存在");
        }
        String name = req.name().trim();
        Category byName = categoryMapper.findByName(name);
        if (byName != null && !byName.getId().equals(id)) {
            throw new BizException(409, "分类「" + name + "」已存在");
        }
        category.setName(name);
        String base = req.slug() == null || req.slug().isBlank() ? SlugUtil.slugify(name) : SlugUtil.slugify(req.slug());
        category.setSlug(uniqueCategorySlug(base, id));
        categoryMapper.updateById(category);
        return toCategoryVO(category);
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (categoryMapper.selectById(id) == null) {
            throw new BizException(404, "分类不存在");
        }
        articleCategoryMapper.deleteByCategoryId(id);
        categoryMapper.deleteById(id);
    }

    /**
     * Resolve tags from explicit ids plus free-form names (creating missing tags by name).
     */
    @Transactional
    public List<Tag> resolveTags(List<Long> ids, List<String> names) {
        LinkedHashMap<Long, Tag> result = new LinkedHashMap<>();
        if (ids != null) {
            for (Long id : ids) {
                if (id == null) {
                    continue;
                }
                Tag tag = tagMapper.selectById(id);
                if (tag != null) {
                    result.put(tag.getId(), tag);
                }
            }
        }
        if (names != null) {
            for (String raw : names) {
                String name = raw == null ? "" : raw.trim();
                if (name.isEmpty()) {
                    continue;
                }
                Tag tag = tagMapper.findByName(name);
                if (tag == null) {
                    tag = new Tag();
                    tag.setName(name);
                    tag.setSlug(uniqueTagSlug(SlugUtil.slugify(name), null));
                    tag.setCreatedAt(TimeUtil.nowUtc());
                    tagMapper.insert(tag);
                }
                result.put(tag.getId(), tag);
            }
        }
        return new ArrayList<>(result.values());
    }

    @Transactional
    public List<Category> resolveCategories(List<Long> ids, List<String> names) {
        LinkedHashMap<Long, Category> result = new LinkedHashMap<>();
        if (ids != null) {
            for (Long id : ids) {
                if (id == null) {
                    continue;
                }
                Category category = categoryMapper.selectById(id);
                if (category != null) {
                    result.put(category.getId(), category);
                }
            }
        }
        if (names != null) {
            for (String raw : names) {
                String name = raw == null ? "" : raw.trim();
                if (name.isEmpty()) {
                    continue;
                }
                Category category = categoryMapper.findByName(name);
                if (category == null) {
                    category = new Category();
                    category.setName(name);
                    category.setSlug(uniqueCategorySlug(SlugUtil.slugify(name), null));
                    category.setCreatedAt(TimeUtil.nowUtc());
                    categoryMapper.insert(category);
                }
                result.put(category.getId(), category);
            }
        }
        return new ArrayList<>(result.values());
    }

    private String uniqueTagSlug(String base, Long excludeId) {
        String slug = (base == null || base.isBlank()) ? "tag-" + System.currentTimeMillis() : base;
        String candidate = slug;
        int n = 2;
        while (true) {
            Tag existing = tagMapper.findBySlug(candidate);
            if (existing == null || existing.getId().equals(excludeId)) {
                return candidate;
            }
            candidate = slug + "-" + n++;
        }
    }

    private String uniqueCategorySlug(String base, Long excludeId) {
        String slug = (base == null || base.isBlank()) ? "category-" + System.currentTimeMillis() : base;
        String candidate = slug;
        int n = 2;
        while (true) {
            Category existing = categoryMapper.findBySlug(candidate);
            if (existing == null || existing.getId().equals(excludeId)) {
                return candidate;
            }
            candidate = slug + "-" + n++;
        }
    }

    private TagVO toTagVO(Tag tag) {
        TagVO vo = new TagVO();
        vo.setId(tag.getId());
        vo.setName(tag.getName());
        vo.setSlug(tag.getSlug());
        vo.setArticleCount(0L);
        return vo;
    }

    private CategoryVO toCategoryVO(Category category) {
        CategoryVO vo = new CategoryVO();
        vo.setId(category.getId());
        vo.setName(category.getName());
        vo.setSlug(category.getSlug());
        vo.setArticleCount(0L);
        return vo;
    }
}
