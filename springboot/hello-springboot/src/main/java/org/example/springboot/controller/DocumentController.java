package org.example.springboot.controller;

import org.example.springboot.common.ApiException;
import org.example.springboot.common.JsonCache;
import org.example.springboot.mapper.DocumentMapper;
import tools.jackson.core.type.TypeReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    @Value("${app.upload-dir}")
    private String uploadDir;

    private final DocumentMapper documentMapper;
    private final JsonCache cache;

    /** 详情缓存 key：与分类缓存用不同前缀，便于按前缀排查 */
    private static final String DETAIL_KEY_PREFIX = org.example.springboot.common.CacheKeys.DETAIL_PREFIX;
    private static final java.time.Duration DETAIL_TTL = java.time.Duration.ofMinutes(5);

    public DocumentController(DocumentMapper documentMapper, JsonCache cache) {
        this.documentMapper = documentMapper;
        this.cache = cache;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("categoryId") int categoryId,
            @RequestAttribute("ctx.userId") int uploaderId) throws IOException {
        //加校验
        if (file.isEmpty()) {
            throw new ApiException(400, "文件为空");
        }
        String safeTitle = title == null ? "" : title.trim();
        if (safeTitle.isEmpty()) {
            throw new ApiException(400, "标题不能为空");
        }
        if (safeTitle.length() > 128) {
            throw new ApiException(400, "标题不能超过128字符");
        }
        //扩展名白名单（注意 originalFilename 可能是 null）
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null) {
            int dot = original.lastIndexOf('.');
            if (dot >= 0) {
                ext = original.substring(dot + 1).toLowerCase();
            }
        }
        // 原始文件名：只用于展示/下载时还原，不能拿它拼路径（客户端说了算，可能含 ../）
        String safeOriginal = original == null ? "" : original.trim();
        if (safeOriginal.length() > 255) {          // 对齐 original_name varchar(255)
            safeOriginal = safeOriginal.substring(0, 255);
        }
        List<String> allowed = List.of("pdf", "doc", "docx", "ppt", "pptx", "txt", "md", "zip");
        if (!allowed.contains(ext)) {
            throw new ApiException(400, "不接受的文件类型");
        }
        long maxBytes = 10L * 1024 * 1024;
        if (file.getSize() > maxBytes) {
            throw new ApiException(400, "文件不能超过 10MB");
        }

        //落盘
        String uuid = UUID.randomUUID().toString().replace("-", "");      // 32 位
        String subDir = java.time.LocalDate.now().toString().replace("-", "/");  // 2026/11/28
        Path dir = Paths.get(uploadDir, subDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        Path target = dir.resolve(uuid + "." + ext);
        file.transferTo(target.toFile());
        String relativePath = subDir + "/" + uuid + "." + ext;   // 存库用相对路径
        System.out.println("已保存: " + relativePath + " / " + file.getSize() + " 字节");

        // ── 第 6 关：写库。写库失败就把刚落盘的文件删掉，避免孤儿文件
        int documentId;
        try {
            // MyBatis 版插入：参数装进 Map，自增 id 由 useGeneratedKeys 回写到 "id" 键
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("title", safeTitle);
            params.put("originalName", safeOriginal);
            params.put("categoryId", categoryId);
            params.put("uploaderId", uploaderId);
            params.put("filePath", relativePath);
            params.put("fileSize", file.getSize());
            params.put("fileType", ext);
            documentMapper.insert(params);
            documentId = ((Number) params.get("id")).intValue();
        } catch (RuntimeException e) {
            Files.deleteIfExists(target);   // 补偿
            throw e;                        // 照旧往上抛，交给 GlobalExceptionHandler
        }

        System.out.println("已入库: id=" + documentId + " / " + relativePath);

        // 注意：Map.of 不允许 null 值，所以这里用的都是校验后的非空变量
        return Map.of(
                "id", documentId,
                "savedAs", relativePath,          // ← 真正存到磁盘的名字
                "originalName", safeOriginal,     // ← 用户上传时的原名（展示用）
                "size", file.getSize(),
                "title", safeTitle,
                "categoryId", categoryId,
                "uploaderId", uploaderId);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable int id,
                                            @RequestAttribute("ctx.userId") int viewerId,
                                            @RequestAttribute("ctx.role") int viewerRole) {
        // MyBatis 查不到返回 null（不像 JdbcTemplate 的 queryForMap 会抛异常）
        Map<String, Object> row = documentMapper.findById(id);
        if (row == null) {
            throw new ApiException(404, "资料不存在");
        }
        boolean admin = isAdmin(viewerRole);
        if (!visible(intOf(row.get("audit_status")), intOf(row.get("uploader_id")), viewerId, admin)) {
            throw new ApiException(404, "资料不存在");
        }
        // 已下架：作者能看（详情页有原因）但不能下载 —— 别让内容继续传播
        Integer auditStatus = intOf(row.get("audit_status"));
        if (auditStatus != null && auditStatus == 0 && !admin) {
            throw new ApiException(403, "该资料已被下架，暂不提供下载");
        }

        Path file = Paths.get(uploadDir, (String) row.get("file_path")).toAbsolutePath().normalize();
        if (!Files.exists(file)) {
            throw new ApiException(404, "文件已丢失，请联系管理员");
        }
        documentMapper.increaseDownloadCount(id);
        // 明细与计数一起落库：一个给列表看（快），一个给统计/去重用（准）。
        // 这里不加 @Transactional：两条写都在同一个连接上、失败方向一致（库挂了就都失败），
        // 而"文件已经开始流式返回"之后不该再抛异常，所以放在返回之前、成一组的最后一步。
        documentMapper.insertDownloadRecord(id, viewerId);
        // 计数变了 → 详情缓存里的 downloadCount 就过期了，删掉让它下次重新回源
        // 这就是"写后失效"：改数据时删缓存，而不是去改缓存里的某个字段（后者容易漏、容易不一致）
        cache.evict(DETAIL_KEY_PREFIX + id);

        String rawName = (String) row.get("original_name");
        if (rawName == null || rawName.isBlank()) {
            rawName = "document";
        }
        String encoded = URLEncoder.encode(rawName, StandardCharsets.UTF_8).replace("+", "%20");

        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"" + encoded + "\"")
                .body(new FileSystemResource(file));
    }

    /**
     * 详情接口：GET /api/documents/{id}
     * 只返回展示需要的字段——file_path 是服务器上的存储路径，属内部结构，前端不需要，
     * 返回出去等于把目录规则告诉对方（和 500 里泄露 /opt 路径是同一类问题）。
     */
    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable int id,
                                      @RequestAttribute("ctx.userId") int viewerId,
                                      @RequestAttribute("ctx.role") int viewerRole) {
        boolean admin = isAdmin(viewerRole);
        String cacheKey = DETAIL_KEY_PREFIX + id;
        // 第一步：查缓存（命中就直接返回，省掉的正是"一次数据库往返"）
        Map<String, Object> cached = cache.get(cacheKey, new TypeReference<Map<String, Object>>() {});
        if (cached != null) {
            // 缓存里只有展示字段；**可见性永远以数据库为准**（主键查一行）。
            // 原因：JsonCache.evict 吞异常，若管理员下架时 evict 失败，旧缓存里的 auditStatus=1
            // 会继续放行——这是外部评审指出的真实漏洞，所以授权不信任缓存里的 auditStatus。
            Map<String, Object> auth = documentMapper.findAuthById(id);
            if (auth == null) {
                throw new ApiException(404, "资料不存在");
            }
            if (!visible(intOf(auth.get("audit_status")), intOf(auth.get("uploader_id")), viewerId, admin)) {
                cache.evict(cacheKey);   // 顺手把脏缓存清掉
                throw new ApiException(404, "资料不存在");
            }
            // 用库里的最新审核状态覆盖缓存值，避免作者在 TTL 内看到旧状态
            cached.put("auditStatus", auth.get("audit_status"));
            cached.put("auditReason", auth.get("audit_reason"));
            return cached;
        }

        // 第二步：未命中 → 回源查库
        Map<String, Object> row = documentMapper.findById(id);
        if (row == null) {
            throw new ApiException(404, "资料不存在");
        }
        if (!visible(intOf(row.get("audit_status")), intOf(row.get("uploader_id")), viewerId, admin)) {
            throw new ApiException(404, "资料不存在");   // 对无权的人，内容和"不存在"一样
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", row.get("id"));
        result.put("title", row.get("title"));
        result.put("originalName", row.get("original_name"));
        result.put("fileType", row.get("file_type"));
        result.put("fileSize", row.get("file_size"));
        result.put("categoryId", row.get("category_id"));
        result.put("uploaderId", row.get("uploader_id"));
        result.put("downloadCount", row.get("download_count"));
        // 审核状态给作者看（管理员下架后，作者能在详情页看到原因）
        result.put("auditStatus", row.get("audit_status"));
        result.put("auditReason", row.get("audit_reason"));
        // created_at 是 java.sql.Timestamp，直接交给 Jackson 会序列化成毫秒数，转成字符串更好读
        result.put("createdAt", String.valueOf(row.get("created_at")));

        // 第三步：回写缓存（必须带 TTL），下次同样请求就不再查库
        cache.put(cacheKey, result, DETAIL_TTL);
        return result;
    }

    /**
     * 列表接口：GET /api/documents?page=1&size=10&categoryId=2&keyword=xxx
     * 两个筛选参数用 Integer/包装类，是因为 int 默认值 0 无法表达"用户根本没传这个参数"，
     * 用 int 会导致 categoryId != null 永远成立，每次都拼上 AND category_id = 0 → 查出 0 条。
     */
    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "10") int size,
                                   @RequestParam(required = false) Integer categoryId,
                                   @RequestParam(required = false) String keyword,
                                   @RequestAttribute("ctx.userId") int viewerId,
                                   @RequestAttribute("ctx.role") int viewerRole) {
        if (page < 1) page = 1;      // 否则 offset 会算成负数 → SQL 语法错 → 500
        if (size < 1) size = 10;
        if (size > 50) size = 50;    // 上限：防止有人传 size=100000 把整表拉进内存
        int offset = (page - 1) * size;
        boolean isAdmin = isAdmin(viewerRole);
        Map<String, Object> result = new LinkedHashMap<>();
        // 总数与列表用同一套条件（含可见性），否则会出现"共 N 条却翻不到最后一页"
        result.put("total", documentMapper.countSearch(categoryId, keyword, null, viewerId, isAdmin));
        result.put("page", page);
        result.put("size", size);
        result.put("items", documentMapper.search(categoryId, keyword, null, viewerId, isAdmin, offset, size));
        return result;
    }


    /**
     * 我的上传：GET /api/documents/mine?page=1&size=10&keyword=xxx
     *
     * <p>为什么单独开接口而不是给 list 加 ?uploaderId=：
     * uploaderId 若从 query 取，"uploaderId=3" 就能翻别人的上传列表 —— 越权。
     * 所以这里只认票里的身份（@RequestAttribute("ctx.userId")），客户端无法指定。
     *
     * <p>与 /{id} 不冲突：PathPattern 比较时字面量段优先于变量段，
     * /api/documents/mine 一定命中本方法，不会被当成 id="mine"。
     */
    @GetMapping("/mine")
    public Map<String, Object> mine(@RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "10") int size,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required=false) Integer categoryId,
                                    @RequestAttribute("ctx.userId") int userId) {
        if (page < 1) page = 1;
        if (size < 1) size = 10;
        if (size > 50) size = 50;
        int offset = (page - 1) * size;
        Map<String, Object> result = new LinkedHashMap<>();
        // 看自己的：viewerId 就是自己，非管理员 → 能看到自己被下架的那些（带 audit_reason）
        result.put("total", documentMapper.countSearch(categoryId, keyword, userId, userId, false));
        result.put("page", page);
        result.put("size", size);
        result.put("items", documentMapper.search(categoryId, keyword, userId, userId, false, offset, size));
        return result;
    }

    /** role >= 2 视为管理员（与 @RequireRole(2) 的判据保持一致） */
    private boolean isAdmin(int role) {
        return role >= 2;
    }

    /**
     * 可见性：只有管理员、公开(1)资料、或作者本人可以看到；其余情况一律拒绝。
     *
     * <p>2026-12-18 改为**默认拒绝**（fail-closed）：只有 auditStatus 明确等于 1 才公开，
     * null 不再视为"通过"——字段缺失/缓存缺键时应偏向保守，而不是放行。
     * 包级可见的 static 纯函数：不启动 Spring 也能由同包单测直接覆盖 24 行真值表；改规则必须同步测试。
     */
    static boolean visible(Integer auditStatus, Integer uploaderId, int viewerId, boolean isAdmin) {
        if (isAdmin) return true;
        if (auditStatus != null && auditStatus == 1) return true;
        return uploaderId != null && uploaderId == viewerId;
    }

    private Integer intOf(Object o) {
        return o == null ? null : ((Number) o).intValue();
    }
}
