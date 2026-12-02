package org.example.springboot.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Map;

@Repository
public class DocumentDao {

    private final JdbcTemplate jdbcTemplate;

    public DocumentDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }
    public Map<String, Object> findById(int id) {
        // SQL: SELECT id, title, original_name, file_path, file_type FROM document WHERE id = ?
        String sql = "SELECT id,title,original_name,file_path,file_type FROM document WHERE id=?";
        return jdbcTemplate.queryForMap(sql,id);
        // 用 queryForMap 查找不到会抛 EmptyResultDataAccessException
    }
    /** 插入一条文档记录，返回数据库生成的自增 id */
    public int insert(String title, String originalName, int categoryId, int uploaderId,
                      String filePath, long fileSize, String fileType) {
        String sql = "INSERT INTO document"
                + "(title, original_name, category_id, uploader_id, file_path, file_size, file_type, audit_status, download_count) "
                + "VALUES(?,?,?,?,?,?,?,0,0)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, title);
            ps.setString(2, originalName);
            ps.setInt(3, categoryId);
            ps.setInt(4, uploaderId);
            ps.setString(5, filePath);
            ps.setLong(6, fileSize);
            ps.setString(7, fileType);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();          // getKey() = getKeyAs(Number.class)
        if (key == null) {
            throw new IllegalStateException("插入后没拿到自增 id");
        }
        return key.intValue();
    }
    /** 下载计数 +1：必须交给数据库做原子自增，不能先查再写 */
    public void increaseDownloadCount(int id) {
        String sql = "UPDATE document SET download_count = download_count + 1 WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }
    private static final String LIST_COLUMNS =
            "id, title, original_name, category_id, uploader_id, "
                    + "file_size, file_type, audit_status, download_count, created_at";

    public java.util.List<java.util.Map<String, Object>> search(
            Integer categoryId, String keyword, int offset, int size) {
        StringBuilder sql = new StringBuilder("SELECT " + LIST_COLUMNS + " FROM document WHERE 1=1");
        java.util.List<Object> args = new java.util.ArrayList<>();
        appendConditions(sql, args, categoryId, keyword);
        sql.append(" ORDER BY created_at DESC, id DESC LIMIT ?, ?");
        args.add(offset);
        args.add(size);
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public int countSearch(Integer categoryId, String keyword) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM document WHERE 1=1");
        java.util.List<Object> args = new java.util.ArrayList<>();
        appendConditions(sql, args, categoryId, keyword);
        Integer n = jdbcTemplate.queryForObject(sql.toString(), Integer.class, args.toArray());
        return n == null ? 0 : n;
    }

    /** 唯一的条件拼装处：list 和 count 共用，保证两边条件永远一致 */
    private void appendConditions(StringBuilder sql, java.util.List<Object> args,
                                  Integer categoryId, String keyword) {
        if (categoryId != null) {
            sql.append(" AND category_id = ?");
            args.add(categoryId);
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND title LIKE ?");
            args.add("%" + keyword.trim() + "%");
        }
    }
}