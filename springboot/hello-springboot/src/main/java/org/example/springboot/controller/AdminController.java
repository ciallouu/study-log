package org.example.springboot.controller;

import org.example.springboot.annotation.RequireRole;
import org.example.springboot.common.ApiException;
import org.example.springboot.common.CacheKeys;
import org.example.springboot.common.JsonCache;
import org.example.springboot.dao.UserDao;
import org.example.springboot.entity.User;
import org.example.springboot.mapper.DocumentMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 管理员接口（授权演示）。
 *
 * <p>路径 /api/admin/** 会被 JwtInterceptor 拦到（因为它在 /api/** 范围内），
 * 所以进来之前一定已经验过票；能不能进来，看方法上那个 @RequireRole(2)。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserDao userDao;
    private final DocumentMapper documentMapper;
    private final JsonCache cache;

    public AdminController(UserDao userDao, DocumentMapper documentMapper, JsonCache cache) {
        this.userDao = userDao;
        this.documentMapper = documentMapper;
        this.cache = cache;
    }

    /** 只有 role >= 2 的人能看全站用户列表。 */
    @RequireRole(2)
    @GetMapping("/users")
    public List<User> listAll(@RequestAttribute("ctx.role") int role) {
        System.out.println("管理员接口被访问，角色 = " + role);
        return userDao.findAllForList();
    }

    /** 对照组：这个接口没贴注解，任何登录用户都能访问。 */
    @GetMapping("/ping")
    public Map<String, Object> ping(@RequestAttribute("ctx.username") String username) {
        return Map.of("msg", "ok", "user", username);
    }

    /**
     * 管理员修改资料审核状态：1 = 通过（上架），0 = 下架并记录原因。
     *
     * <p>用 PATCH 而不是 PUT：只改 audit_status / audit_reason 两个字段，不是整体替换资源。
     * 改完必须 evict 详情缓存，否则 5 分钟内作者仍能从缓存里看到旧状态。
     */
    @RequireRole(2)
    @PatchMapping("/documents/{id}/audit")
    public Map<String, Object> audit(@PathVariable int id,
                                     @RequestBody AuditRequest req,
                                     @RequestAttribute("ctx.username") String operator) {
        if (req.status() != 0 && req.status() != 1) {
            throw new ApiException(400, "status 只能是 0（下架）或 1（通过）");
        }
        int affected = documentMapper.updateAudit(id, req.status(), req.status() == 0 ? req.reason() : null);
        if (affected == 0) {
            throw new ApiException(404, "资料不存在");
        }
        cache.evict(CacheKeys.detail(id));
        System.out.printf("管理员 %s 把资料 %d 的状态改为 %d（原因：%s）%n", operator, id, req.status(), req.reason());
        return Map.of("id", id, "auditStatus", req.status(), "auditReason", req.status() == 0 ? req.reason() : "");
    }

    /** 请求体：status 必填，reason 仅下架时有意义。 */
    public record AuditRequest(int status, String reason) {
    }
}
