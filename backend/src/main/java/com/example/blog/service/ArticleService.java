package com.example.blog.service;

import com.example.blog.common.BizException;
import com.example.blog.common.ExcerptUtil;
import com.example.blog.common.PageResult;
import com.example.blog.common.SlugUtil;
import com.example.blog.common.TimeUtil;
import com.example.blog.dto.ArticleRequest;
import com.example.blog.entity.Article;
import com.example.blog.entity.Category;
import com.example.blog.entity.Tag;
import com.example.blog.mapper.ArticleCategoryMapper;
import com.example.blog.mapper.ArticleMapper;
import com.example.blog.mapper.ArticleTagMapper;
import com.example.blog.vo.ArticleCategoryRow;
import com.example.blog.vo.ArticleTagRow;
import com.example.blog.vo.ArticleVO;
import com.example.blog.vo.CategoryVO;
import com.example.blog.vo.TagVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class ArticleService {

    private static final Logger log = LoggerFactory.getLogger(ArticleService.class);
    private static final Set<String> STATUSES = Set.of("DRAFT", "PUBLISHED", "SCHEDULED");

    private final ArticleMapper articleMapper;
    private final ArticleTagMapper articleTagMapper;
    private final ArticleCategoryMapper articleCategoryMapper;
    private final TaxonomyService taxonomyService;
    private final FrontmatterParser frontmatterParser;

    public ArticleService(ArticleMapper articleMapper,
                          ArticleTagMapper articleTagMapper,
                          ArticleCategoryMapper articleCategoryMapper,
                          TaxonomyService taxonomyService,
                          FrontmatterParser frontmatterParser) {
        this.articleMapper = articleMapper;
        this.articleTagMapper = articleTagMapper;
        this.articleCategoryMapper = articleCategoryMapper;
        this.taxonomyService = taxonomyService;
        this.frontmatterParser = frontmatterParser;
    }

    // ------------------------------------------------------------------ public reads

    public PageResult<ArticleVO> listPublic(int page, int size, String tag, String category, String q) {
        page = Math.max(1, page);
        size = Math.min(Math.max(size, 1), 50);
        String tagSlug = blankToNull(tag);
        String categorySlug = blankToNull(category);
        String keyword = blankToNull(q);
        long total = articleMapper.countPublic(tagSlug, categorySlug, keyword);
        List<Article> list = total == 0 ? List.of()
                : articleMapper.selectPublicList((page - 1) * size, size, tagSlug, categorySlug, keyword);
        return PageResult.of(toVOs(list, false), total, page, size);
    }

    public PageResult<ArticleVO> searchPublic(String q, int page, int size) {
        page = Math.max(1, page);
        size = Math.min(Math.max(size, 1), 50);
        String keyword = blankToNull(q);
        if (keyword == null) {
            return PageResult.of(List.of(), 0, page, size);
        }
        long total = 0;
        List<Article> list = List.of();
        try {
            total = articleMapper.countSearchPublic(keyword);
            if (total > 0) {
                list = articleMapper.searchPublic(keyword, (page - 1) * size, size);
            }
        } catch (Exception e) {
            log.warn("FULLTEXT search failed, falling back to LIKE: {}", e.getMessage());
            total = 0;
        }
        if (total == 0) {
            return listPublic(page, size, null, null, keyword);
        }
        return PageResult.of(toVOs(list, false), total, page, size);
    }

    public ArticleVO getPublicBySlug(String slug) {
        Article article = articleMapper.selectPublicBySlug(slug);
        if (article == null) {
            throw new BizException(404, "文章不存在或尚未发布");
        }
        return toVOs(List.of(article), true).get(0);
    }

    // ------------------------------------------------------------------ admin reads

    public PageResult<ArticleVO> listAdmin(int page, int size, String status, String q) {
        page = Math.max(1, page);
        size = Math.min(Math.max(size, 1), 100);
        String st = blankToNull(status);
        if (st != null) {
            st = st.toUpperCase(Locale.ROOT);
        }
        String keyword = blankToNull(q);
        long total = articleMapper.countAdmin(st, keyword);
        List<Article> list = total == 0 ? List.of()
                : articleMapper.selectAdminList((page - 1) * size, size, st, keyword);
        return PageResult.of(toVOs(list, false), total, page, size);
    }

    public ArticleVO getAdmin(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new BizException(404, "文章不存在");
        }
        return toVOs(List.of(article), true).get(0);
    }

    public ArticleVO findBySlugAdminView(String slug) {
        Article article = articleMapper.selectPublicBySlug(slug);
        if (article == null) {
            throw new BizException(404, "文章不存在或尚未发布");
        }
        return toVOs(List.of(article), true).get(0);
    }

    // ------------------------------------------------------------------ admin writes

    @Transactional
    public ArticleVO create(ArticleRequest req, Long authorId) {
        String status = normalizeStatus(req.status());
        LocalDateTime now = TimeUtil.nowUtc();
        LocalDateTime publishAt = TimeUtil.parseToUtcLocal(req.publishAt());
        if ("PUBLISHED".equals(status) && publishAt == null) {
            publishAt = now;
        }
        if ("SCHEDULED".equals(status)) {
            if (publishAt == null) {
                throw new BizException(400, "定时发布需要设置发布时间");
            }
            if (!publishAt.isAfter(now)) {
                status = "PUBLISHED";
            }
        }
        String base = req.slug() != null && !req.slug().isBlank() ? req.slug() : req.title();
        String slug = uniqueSlug(SlugUtil.slugify(base), null);

        Article article = new Article();
        article.setSlug(slug);
        article.setTitle(req.title().trim());
        article.setContent(req.content());
        article.setExcerpt(req.excerpt() == null || req.excerpt().isBlank()
                ? ExcerptUtil.fromMarkdown(req.content(), 150) : req.excerpt().trim());
        article.setCoverImage(blankToNull(req.coverImage()));
        article.setStatus(status);
        article.setPublishAt(publishAt);
        article.setAuthorId(authorId);
        article.setViewCount(0L);
        article.setCreatedAt(now);
        article.setUpdatedAt(now);
        articleMapper.insert(article);
        replaceRelations(article.getId(), req);
        return getAdmin(article.getId());
    }

    @Transactional
    public ArticleVO update(Long id, ArticleRequest req) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new BizException(404, "文章不存在");
        }
        String status = normalizeStatus(req.status());
        LocalDateTime now = TimeUtil.nowUtc();
        LocalDateTime publishAt = TimeUtil.parseToUtcLocal(req.publishAt());
        if ("PUBLISHED".equals(status) && publishAt == null) {
            publishAt = article.getPublishAt() != null ? article.getPublishAt() : now;
        }
        if ("SCHEDULED".equals(status)) {
            if (publishAt == null) {
                throw new BizException(400, "定时发布需要设置发布时间");
            }
            if (!publishAt.isAfter(now)) {
                status = "PUBLISHED";
            }
        }

        if (req.slug() != null && !req.slug().isBlank()) {
            String desired = SlugUtil.slugify(req.slug());
            if (!desired.equals(article.getSlug())) {
                article.setSlug(uniqueSlug(desired, id));
            }
        }
        article.setTitle(req.title().trim());
        article.setContent(req.content());
        article.setExcerpt(req.excerpt() == null || req.excerpt().isBlank()
                ? ExcerptUtil.fromMarkdown(req.content(), 150) : req.excerpt().trim());
        article.setCoverImage(blankToNull(req.coverImage()));
        article.setStatus(status);
        article.setPublishAt(publishAt);
        article.setUpdatedAt(now);
        articleMapper.updateById(article);
        replaceRelations(id, req);
        return getAdmin(id);
    }

    @Transactional
    public void delete(Long id) {
        if (articleMapper.selectById(id) == null) {
            throw new BizException(404, "文章不存在");
        }
        articleMapper.deleteById(id);
    }

    private void replaceRelations(Long articleId, ArticleRequest req) {
        articleTagMapper.deleteByArticleId(articleId);
        articleCategoryMapper.deleteByArticleId(articleId);
        List<Tag> tags = taxonomyService.resolveTags(req.tagIds(), req.tagNames());
        for (Tag tag : tags) {
            articleTagMapper.insertIgnore(articleId, tag.getId());
        }
        List<Category> categories = taxonomyService.resolveCategories(req.categoryIds(), req.categoryNames());
        for (Category category : categories) {
            articleCategoryMapper.insertIgnore(articleId, category.getId());
        }
    }

    // ------------------------------------------------------------------ markdown import / export

    @Transactional
    public ArticleVO importMarkdown(String filename, String content) {
        FrontmatterParser.Parsed parsed = frontmatterParser.parse(content);
        Map<String, Object> attrs = parsed.getAttrs();
        String baseName = filename == null ? "" : filename.replaceAll("(?i)\\.(md|markdown)$", "").trim();
        String title = str(attrs.get("title"), baseName);
        if (title == null || title.isBlank()) {
            title = "未命名文章";
        }
        String slug = str(attrs.get("slug"), null);
        String excerpt = str(attrs.get("excerpt"), str(attrs.get("description"), null));
        String cover = str(attrs.get("coverImage"), str(attrs.get("cover"), str(attrs.get("image"), null)));

        List<String> tagNames = toStringList(attrs.get("tags"));
        List<String> categoryNames = toStringList(attrs.get("categories"));
        if (categoryNames.isEmpty()) {
            categoryNames = toStringList(attrs.get("category"));
        }

        LocalDateTime date = firstNonNull(
                TimeUtil.parseFrontmatterDate(attrs.get("date")),
                TimeUtil.parseFrontmatterDate(attrs.get("publishAt")),
                TimeUtil.parseFrontmatterDate(attrs.get("publishedAt")));
        String rawStatus = str(attrs.get("status"), null);
        boolean draftFlag = truthy(attrs.get("draft")) || "draft".equalsIgnoreCase(rawStatus == null ? "" : rawStatus);

        String status;
        if (draftFlag) {
            status = "DRAFT";
        } else if ("scheduled".equalsIgnoreCase(rawStatus == null ? "" : rawStatus)
                || (date != null && date.isAfter(TimeUtil.nowUtc()))) {
            status = "SCHEDULED";
        } else {
            status = "PUBLISHED";
        }

        ArticleRequest req = new ArticleRequest(
                title,
                slug,
                parsed.getBody() == null || parsed.getBody().isBlank() ? "（空正文）" : parsed.getBody(),
                excerpt,
                cover,
                status,
                date == null ? null : date.toInstant(ZoneOffset.UTC).toString(),
                null,
                null,
                tagNames,
                categoryNames);
        return create(req, null);
    }

    public String exportMarkdown(Long id) {
        ArticleVO vo = getAdmin(id);
        StringBuilder sb = new StringBuilder();
        sb.append("---\n");
        sb.append("title: ").append(yamlQuote(vo.title())).append('\n');
        sb.append("slug: ").append(yamlQuote(vo.slug())).append('\n');
        if (vo.excerpt() != null && !vo.excerpt().isBlank()) {
            sb.append("excerpt: ").append(yamlQuote(vo.excerpt())).append('\n');
        }
        if (vo.coverImage() != null && !vo.coverImage().isBlank()) {
            sb.append("coverImage: ").append(yamlQuote(vo.coverImage())).append('\n');
        }
        LocalDateTime date = vo.publishAt() != null ? vo.publishAt() : vo.createdAt();
        if (date != null) {
            sb.append("date: ").append(date.toInstant(ZoneOffset.UTC)).append('\n');
        }
        sb.append("status: ").append(vo.status()).append('\n');
        sb.append("draft: ").append(!"PUBLISHED".equals(vo.status())).append('\n');
        if (!vo.tags().isEmpty()) {
            sb.append("tags:\n");
            for (TagVO tag : vo.tags()) {
                sb.append("  - ").append(yamlQuote(tag.getName())).append('\n');
            }
        }
        if (!vo.categories().isEmpty()) {
            sb.append("categories:\n");
            for (CategoryVO category : vo.categories()) {
                sb.append("  - ").append(yamlQuote(category.getName())).append('\n');
            }
        }
        sb.append("---\n\n");
        sb.append(vo.content() == null ? "" : vo.content());
        return sb.toString();
    }

    // ------------------------------------------------------------------ helpers

    private List<ArticleVO> toVOs(List<Article> articles, boolean withContent) {
        if (articles.isEmpty()) {
            return List.of();
        }
        List<Long> ids = articles.stream().map(Article::getId).toList();
        Map<Long, List<TagVO>> tagMap = new HashMap<>();
        for (ArticleTagRow row : articleTagMapper.selectRowsByArticleIds(ids)) {
            TagVO vo = new TagVO();
            vo.setId(row.getId());
            vo.setName(row.getName());
            vo.setSlug(row.getSlug());
            tagMap.computeIfAbsent(row.getArticleId(), k -> new ArrayList<>()).add(vo);
        }
        Map<Long, List<CategoryVO>> categoryMap = new HashMap<>();
        for (ArticleCategoryRow row : articleCategoryMapper.selectRowsByArticleIds(ids)) {
            CategoryVO vo = new CategoryVO();
            vo.setId(row.getId());
            vo.setName(row.getName());
            vo.setSlug(row.getSlug());
            categoryMap.computeIfAbsent(row.getArticleId(), k -> new ArrayList<>()).add(vo);
        }
        List<ArticleVO> result = new ArrayList<>(articles.size());
        for (Article a : articles) {
            result.add(new ArticleVO(
                    a.getId(), a.getSlug(), a.getTitle(), a.getExcerpt(), a.getCoverImage(), a.getStatus(),
                    a.getPublishAt(), a.getCreatedAt(), a.getUpdatedAt(), a.getViewCount(), a.getAuthorId(),
                    withContent ? a.getContent() : null,
                    tagMap.getOrDefault(a.getId(), List.of()),
                    categoryMap.getOrDefault(a.getId(), List.of())));
        }
        return result;
    }

    private String uniqueSlug(String base, Long excludeId) {
        String slug = (base == null || base.isBlank()) ? "post-" + System.currentTimeMillis() : base;
        String candidate = slug;
        int n = 2;
        while (true) {
            Article existing = null;
            try {
                existing = articleMapper.selectOne(
                        new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Article>()
                                .eq("slug", candidate).last("LIMIT 1"));
            } catch (Exception ignored) {
            }
            if (existing == null || (excludeId != null && existing.getId().equals(excludeId))) {
                return candidate;
            }
            candidate = slug + "-" + n++;
        }
    }

    private String normalizeStatus(String raw) {
        String status = raw == null || raw.isBlank() ? "DRAFT" : raw.trim().toUpperCase(Locale.ROOT);
        if (!STATUSES.contains(status)) {
            throw new BizException(400, "无效的文章状态: " + raw);
        }
        return status;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String str(Object value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String s = String.valueOf(value).trim();
        return s.isEmpty() ? defaultValue : s;
    }

    private static boolean truthy(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof Number n) {
            return n.intValue() != 0;
        }
        String s = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
        return s.equals("true") || s.equals("yes") || s.equals("1") || s.equals("on");
    }

    private static List<String> toStringList(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof Collection<?> collection) {
            List<String> result = new ArrayList<>();
            for (Object item : collection) {
                if (item != null) {
                    String s = String.valueOf(item).trim();
                    if (!s.isEmpty()) {
                        result.add(s);
                    }
                }
            }
            return result;
        }
        String raw = String.valueOf(value);
        List<String> result = new ArrayList<>();
        for (String part : raw.split("[,，]")) {
            String s = part.trim();
            if (!s.isEmpty()) {
                result.add(s);
            }
        }
        return result;
    }

    @SafeVarargs
    private static <T> T firstNonNull(T... values) {
        for (T value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static String yamlQuote(String s) {
        if (s == null) {
            return "\"\"";
        }
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "") + "\"";
    }
}
