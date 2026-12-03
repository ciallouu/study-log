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
        // 详情页要展示大小/分类/下载次数/时间，所以这里把列查全（file_path 只给下载用，详情接口不返回）
        String sql = "SELECT id,title,original_name,file_path,file_type,file_size,"
                + "category_id,uploader_id,download_count,created_at FROM document WHERE id=?";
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
        // WHERE 1=1 是"占位的恒真条件"：SQL 语法要求 WHERE 只能出现一次、AND 必须挂在已有条件后面，
        // 有了它，后面每个可选条件都能无脑用 " AND " 开头，不必判断"我是不是第一个条件"。
        StringBuilder sql = new StringBuilder("SELECT " + LIST_COLUMNS + " FROM document WHERE 1=1");
        // args 与 SQL 里的 ? 是"按位置一一对应"：第 n 个 ? 取 args[n-1]，数量和顺序都必须完全一致，
        // 顺序错了不会报错，只会查出错误的数据（最危险的静默 bug）。
        java.util.List<Object> args = new java.util.ArrayList<>();
        appendConditions(sql, args, categoryId, keyword);
        // id DESC 不是装饰：created_at 不唯一，同秒插入的多行之间数据库可以任意排列，
        // 而 LIMIT 分页每次都是重新查一遍 → 顺序不稳定就会出现"第 2 页重复第 1 页、某些行永远翻不到"。
        // 加上唯一键 id 后排序键组合唯一，每次返回顺序完全一致（稳定排序 / total ordering）。
        sql.append(" ORDER BY created_at DESC, id DESC LIMIT ?, ?");
        args.add(offset);   // 对应倒数第 2 个 ?，offset = 跳过多少行（不是页码：(page-1)*size）
        args.add(size);     // 对应最后一个 ?
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public int countSearch(Integer categoryId, String keyword) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM document WHERE 1=1");
        java.util.List<Object> args = new java.util.ArrayList<>();
        appendConditions(sql, args, categoryId, keyword);
        Integer n = jdbcTemplate.queryForObject(sql.toString(), Integer.class, args.toArray());
        return n == null ? 0 : n;
    }

    /**
     * 条件拼装的唯一入口：search（取数据）和 countSearch（取总数）都只调它。
     * 为什么不各写一遍：两处手写同样 if，将来加一个筛选条件时改了一处忘了另一处，
     * 就会出现"总数说 44 条、实际翻到第 5 页就空了"——这类 bug 极难发现，只能靠结构上消灭它。
     * params 只能是值（? 占位），绝不把用户输入拼进 SQL 字符串，否则就是 SQL 注入。
     */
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