package org.example.springboot.controller;

import org.example.springboot.annotation.RequireRole;
import org.example.springboot.dao.UserDao;
import org.example.springboot.entity.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户列表：**仅管理员可见**，且只返回展示字段。
 *
 * <p>2026-12-18 安全修复（两份外部评审的共同发现）：
 * 原实现只要登录（role=1）就能拿到全站用户的 phone 列——属于越权读取个人信息。
 * 现在改为 @RequireRole(2)，并用 record DTO 明确白名单字段（id / username / role / createdAt），
 * 从类型上杜绝"再顺手多查一列"。
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserDao userDao;

    public UserController(UserDao userDao) {
        this.userDao = userDao;
    }

    /** 明确的对外字段白名单：不含 phone、不含 password_hash。 */
    public record UserView(int id, String username, int role, String createdAt) {}

    @RequireRole(2)
    @GetMapping
    public List<UserView> list(@RequestAttribute("ctx.userId") int userId) {
        System.out.println("管理员访问用户列表，访问者 id = " + userId);
        return userDao.findAllForList().stream()
                .map(UserController::toView)
                .toList();
    }

    private static UserView toView(User u) {
        return new UserView(
                u.getId() == null ? 0 : u.getId(),
                u.getUsername(),
                u.getRole() == null ? 0 : u.getRole(),
                u.getCreatedAt() == null ? "" : u.getCreatedAt().toString());
    }
}
