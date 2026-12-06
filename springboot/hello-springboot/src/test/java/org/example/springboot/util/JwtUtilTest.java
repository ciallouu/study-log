package org.example.springboot.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * JwtUtil 的单元测试。
 *
 * 为什么不用 @SpringBootTest：
 *   这个类只测 JwtUtil 自身的逻辑（签票 / 验票），不需要数据库、Redis、Tomcat。
 *   直接 new 出被测对象，跑一次是毫秒级；@SpringBootTest 要起整个容器，慢几十秒。
 *
 * 「测试」在做的事只有一句：把"我以为它对"变成"机器证明它对"。
 */
class JwtUtilTest {

    // HS256 要求密钥 >= 32 字节；这里 64 个字符
    private static final String SECRET =
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    // 另一个密钥：用来证明"签名真的在起作用"，而不是"格式对就放行"
    private static final String OTHER_SECRET =
            "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET, 120);   // 120 分钟有效

    /**
     * 用例 1：签出来再解析，三个字段要原样回来（round-trip）
     */
    @Test
    void createAndParse_roundTrip() {
        String token = jwtUtil.createToken(7, "zhangsan", 1);

        Claims claims = jwtUtil.parse(token);

        // assertEquals(期望值, 实际值)：相等就安静返回，不等就抛 AssertionError
        assertEquals("7", claims.getSubject());                          // sub = String.valueOf(userId)
        assertEquals("zhangsan", claims.get("username", String.class));  // 自定义 claim 用 get(名字, 类型)
        assertEquals(1, claims.get("role", Integer.class));              // role 是数字
    }

    /**
     * 用例 2：改 payload 但不动签名 —— 必须抛异常（这是 JWT 的安全核心）
     */
    @Test
    void parse_tamperedPayload_throws() {
        String token = jwtUtil.createToken(7, "zhangsan", 1);
        String tampered = tamperRole(token);

        // lambda 里写的才是"被测的动作"，assertThrows 自己去 try-catch 它
        assertThrows(JwtException.class, () -> jwtUtil.parse(tampered));
    }

    /**
     * 用例 3：已过期的票必须抛 ExpiredJwtException
     * （它是 JwtException 的子类：断言子类更精确，能把"过期"和"签名错"区分开）
     */
    @Test
    void parse_expired_throws() {
        JwtUtil shortLived = new JwtUtil(SECRET, -1);      // -1 分钟 = 签发即过期
        String token = shortLived.createToken(7, "zhangsan", 1);

        assertThrows(ExpiredJwtException.class, () -> shortLived.parse(token));
    }

    /**
     * 用例 4：垃圾输入必须抛异常，而不是返回 null 或当成合法票
     */
    @Test
    void parse_garbage_throws() {
        assertThrows(JwtException.class, () -> jwtUtil.parse("abc"));   // 不是三段
        // 空串和 null 都是在 jjwt 入口被参数校验拦掉的，抛的是 IllegalArgumentException，
        // 不是 JwtException —— 这条是跑测试跑出来的，我原先以为空串会走解析失败
        assertThrows(IllegalArgumentException.class, () -> jwtUtil.parse(""));
        assertThrows(IllegalArgumentException.class, () -> jwtUtil.parse(null));
    }

    /**
     * 用例 5：过期秒数换算正确（120 分钟 -> 7200 秒）
     */
    @Test
    void expireSeconds_isMinutesTimes60() {
        assertEquals(7200L, jwtUtil.getExpireSeconds());
    }

    /**
     * 用例 6：用别的密钥签的票，本服务必须拒绝
     * —— 证明"签名校验真的在跑"，而不是只检查格式
     */
    @Test
    void parse_wrongSecret_throws() {
        JwtUtil attacker = new JwtUtil(OTHER_SECRET, 120);
        String forged = attacker.createToken(7, "zhangsan", 2);   // 攻击者还想给自己管理员角色

        assertThrows(JwtException.class, () -> jwtUtil.parse(forged));
    }

    // ===== 工具方法：模拟"篡改票面"的攻击者，签名段完全不动 =====

    private static String tamperRole(String token) {
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String patched = payload.replace("\"role\":1", "\"role\":2");
        String newPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(patched.getBytes(StandardCharsets.UTF_8));
        return parts[0] + "." + newPayload + "." + parts[2];
    }
}
