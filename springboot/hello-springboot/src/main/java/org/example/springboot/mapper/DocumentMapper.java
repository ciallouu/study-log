package org.example.springboot.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 资料表的持久层：这一层改用 MyBatis（对照 UserDao 仍在用 JdbcTemplate）。
 *
 * <p>为什么用 Map 而不用实体：列表/详情接口的返回字段是"按需裁剪"的（故意不下发 file_path），
 * 用 Map 可以精确控制 SELECT 列；等字段稳定、需要类型安全时再引入实体类。
 *
 * <p>两个方法都要 @Param 命名：MyBatis 多参数时默认只能用 arg0/arg1 或 param1/param2，
 * 而 XML 里 #{categoryId} 这种可读名字必须靠 @Param 提供，否则会报 Parameter 'categoryId' not found。
 */
@Mapper
public interface DocumentMapper {

    /** 详情/下载用：查全列（含 file_path），查不到返回 null */
    Map<String, Object> findById(@Param("id") int id);

    /**
     * 权限判定专用：只取可见性相关的 3 列（audit_status / uploader_id / audit_reason）。
     * 缓存命中后仍要回源查这一次，保证"下架"立刻生效、不依赖 evict 是否成功。
     */
    Map<String, Object> findAuthById(@Param("id") int id);

    /**
     * 列表用：动态条件 + 稳定排序 + 分页。
     *
     * <p>viewerId / isAdmin 是"可见性"参数（不是筛选条件）：
     * 管理员看全部，登录用户看"已通过 + 自己上传的"，游客只看已通过。
     */
    List<Map<String, Object>> search(@Param("categoryId") Integer categoryId,
                                     @Param("keyword") String keyword,
                                     @Param("uploaderId") Integer uploaderId,
                                     @Param("viewerId") Integer viewerId,
                                     @Param("isAdmin") boolean isAdmin,
                                     @Param("offset") int offset,
                                     @Param("size") int size);

    /** 总数：必须与 search 用完全相同的条件，否则会出现"总数 44 条却翻不到第 5 页" */
    int countSearch(@Param("categoryId") Integer categoryId,
                    @Param("keyword") String keyword,
                    @Param("uploaderId") Integer uploaderId,
                    @Param("viewerId") Integer viewerId,
                    @Param("isAdmin") boolean isAdmin);


    /** 插入：自增主键通过 useGeneratedKeys 回写到参数 Map 的 "id" 键 */
    int insert(Map<String, Object> params);

    /** 下载计数：交给数据库做原子自增 */
    void increaseDownloadCount(@Param("id") int id);

    /**
     * 写一条下载明细。和 increaseDownloadCount 一起在下载成功后调用：
     * 计数用于列表展示（快），明细用于统计与去重（准）。
     */
    int insertDownloadRecord(@Param("documentId") int documentId, @Param("userId") int userId);

    /**
     * 管理员修改审核状态：status 1 = 通过（上架），0 = 下架；reason 下架原因，恢复时传 null。
     * 返回受影响行数（0 表示 id 不存在）。
     */
    int updateAudit(@Param("id") int id,
                    @Param("status") int status,
                    @Param("reason") String reason);
}
