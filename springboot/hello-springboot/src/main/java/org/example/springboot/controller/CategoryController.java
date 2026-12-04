package org.example.springboot.controller;

import tools.jackson.core.type.TypeReference;
import org.example.springboot.common.JsonCache;
import org.example.springboot.mapper.CategoryMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * 分类接口：GET /api/categories
 * 只读、数据极小（4 行）、几乎不变，是缓存最合适的对象。
 */
@RestController
public class CategoryController {

    /** 缓存 key 带版本号：将来改了返回结构，改 v2 即可让旧缓存自然失效，不用手动清 */
    private static final String CACHE_KEY = "cache:categories:v1";
    private static final Duration TTL = Duration.ofMinutes(10);

    private final CategoryMapper categoryMapper;
    private final JsonCache cache;

    public CategoryController(CategoryMapper categoryMapper, JsonCache cache) {
        this.categoryMapper = categoryMapper;
        this.cache = cache;
    }

    @GetMapping("/api/categories")
    public List<Map<String, Object>> list() {
        // Cache-Aside：先查缓存 → 未命中查库 → 回写缓存
        List<Map<String, Object>> cached = cache.get(CACHE_KEY, new TypeReference<List<Map<String, Object>>>() {});
        if (cached != null) {
            return cached;
        }
        List<Map<String, Object>> rows = categoryMapper.findAll();
        cache.put(CACHE_KEY, rows, TTL);
        return rows;
    }
}
