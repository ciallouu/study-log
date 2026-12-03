package org.example.springboot.controller;

import org.springframework.core.io.Resource;
import org.example.springboot.common.ApiException;
import org.example.springboot.dao.DocumentDao;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.dao.EmptyResultDataAccessException;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController// ← 缺：登记成 Bean，并且返回值自动转 JSON
@RequestMapping("/api/documents")        // ← 缺：路径前缀，让请求落进 /api/** 被拦截器管
public class DocumentController {
    @Value("${app.upload-dir}")
    private String uploadDir;
    private final DocumentDao documentDao;

    public DocumentController(DocumentDao documentDao) {
        this.documentDao = documentDao;
    }
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("categoryId") int categoryId,
            @RequestAttribute("ctx.userId") int uploaderId) throws IOException {
        //加校验
        if(file.isEmpty()){
            throw new ApiException(400,"文件为空");
        }
        String safeTitle = title ==null ? "":title.trim();
        if(safeTitle.isEmpty()){
            throw new ApiException(400,"标题不能为空");
        }
        if(safeTitle.length() > 128){
            throw new ApiException(400,"标题不能超过128字符");
        }
        //扩展名白名单（注意 originalFilename 可能是 null
        String original= file.getOriginalFilename();
        String ext="";
        if(original != null){
            int dot = original.lastIndexOf('.');
            if(dot >= 0){
                ext = original.substring(dot + 1).toLowerCase();
            }
        }
        // 原始文件名：只用于展示/下载时还原，不能拿它拼路径（客户端说了算，可能含 ../）
        String safeOriginal = original == null ? "" : original.trim();
        if (safeOriginal.length() > 255) {          // 对齐 original_name varchar(255)
            safeOriginal = safeOriginal.substring(0, 255);
        }
        List<String> allowed=List.of("pdf","doc","docx","ppt","pptx","txt","md","zip");
        if(!allowed.contains(ext)){
            throw new ApiException(400,"不接受的文件类型");
        }
        long maxBytes = 10L *1024 * 1024;
        if(file.getSize()>maxBytes){
            throw new ApiException(400,"文件不能超过 10MB");
        }

        //落盘
        String uuid = UUID.randomUUID().toString().replace("-", "");      // 32 位
        String subDir = java.time.LocalDate.now().toString().replace("-", "/");  // 2026/11/28
        Path dir = Paths.get(uploadDir, subDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        Path target = dir.resolve(uuid + "." + ext);
        file.transferTo(target.toFile());
        String relativePath = subDir + "/" + uuid + "." + ext;//存库用相对路径
        System.out.println("已保存: " + relativePath + " / " + file.getSize() + " 字节");
        // ── 第 6 关：写库。写库失败就把刚落盘的文件删掉，避免孤儿文件
        int documentId;
        try {
            documentId = documentDao.insert(
                    safeTitle, safeOriginal, categoryId, uploaderId, relativePath, file.getSize(), ext);
        } catch (RuntimeException e) {
            Files.deleteIfExists(target);   // 补偿
            throw e;                        // 照旧往上抛，交给 GlobalExceptionHandler
        }

        System.out.println("已入库: id=" + documentId + " / " + relativePath);

        // 注意：Map.of 不允许 null 值，而 getOriginalFilename/getContentType 可能返回 null
        return Map.of(
                "id",           documentId,
                "savedAs",    relativePath,        // ← 真正存到磁盘的名字
                "originalName", safeOriginal,      // ← 用户上传时的原名（展示用）
                "size",       file.getSize(),
                "title",      safeTitle,           // ← 用校验后的
                "categoryId", categoryId,
                "uploaderId", uploaderId);

    }
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable int id) {
        Map<String, Object> row;
        try {
            row = documentDao.findById(id);
        } catch (EmptyResultDataAccessException e) {
            throw new ApiException(404, "资料不存在");
        }

        Path file = Paths.get(uploadDir, (String) row.get("file_path")).toAbsolutePath().normalize();
        if (!Files.exists(file)) {
            throw new ApiException(404, "文件已丢失，请联系管理员");
        }
        documentDao.increaseDownloadCount(id);
        Resource resource = new FileSystemResource(file);

        String rawName = (String) row.get("original_name");
        if (rawName == null || rawName.isBlank()) {
            rawName = "document";
        }
        String encoded = URLEncoder.encode(rawName, StandardCharsets.UTF_8).replace("+", "%20");

        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"" + encoded + "\"")
                .body(resource);
    }
    /**
     * 详情接口：GET /api/documents/{id}
     * 只返回展示需要的字段——file_path 是服务器上的存储路径，属内部结构，前端不需要，
     * 返回出去等于把目录规则告诉对方（和 500 里泄露 /opt 路径是同一类问题）。
     */
    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable int id) {
        Map<String, Object> row;
        try {
            row = documentDao.findById(id);
        } catch (EmptyResultDataAccessException e) {
            throw new ApiException(404, "资料不存在");
        }
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("id", row.get("id"));
        result.put("title", row.get("title"));
        result.put("originalName", row.get("original_name"));
        result.put("fileType", row.get("file_type"));
        result.put("fileSize", row.get("file_size"));
        result.put("categoryId", row.get("category_id"));
        result.put("uploaderId", row.get("uploader_id"));
        result.put("downloadCount", row.get("download_count"));
        // created_at 是 java.sql.Timestamp，直接交给 Jackson 会序列化成毫秒数，转成字符串更好读
        result.put("createdAt", String.valueOf(row.get("created_at")));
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
                                    @RequestParam(required = false) String keyword) {
        if (page < 1) page = 1;      // 否则 offset 会算成负数 → SQL 语法错 → 500
        if (size < 1) size = 10;
        if (size > 50) size = 50;    // 上限：防止有人传 size=100000 把整表拉进内存
        int offset = (page - 1) * size;
        return Map.of(
                "total", documentDao.countSearch(categoryId, keyword),   // 总数与列表用同一套条件
                "page", page,
                "size", size,
                "items", documentDao.search(categoryId, keyword, offset, size));
    }
}