package org.example.springboot.common;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 极薄的 JSON 缓存工具（Cache-Aside 模式）。
 *
 * <p>为什么存 JSON 字符串而不是 Java 对象：可读（redis-cli 里直接看得懂）、跨语言、
 * 不依赖序列化器配置；代价是多一次 JSON 编解码（本地实测 <0.1ms，可接受）。
 *
 * <p>三个设计原则：
 * <ol>
 *   <li><b>缓存故障不能拖垮主流程</b>：所有 Redis 异常在这里被吞掉并降级为"未命中"，
 *       调用方永远只看到"有数据/没数据"，不会看到 500。这是 3.1 节失败分支表里"Redis 不可用"的实现。</li>
 *   <li><b>开关可控</b>：app.cache.enabled=false 时全部走数据库，压测就是靠这个开关做前后对比。</li>
 *   <li><b>TTL 必须显式给</b>：不允许无过期时间的缓存，否则数据一旦写错就永远错。</li>
 * </ol>
 */
@Component
public class JsonCache {

    private static final Logger log = LoggerFactory.getLogger(JsonCache.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final boolean enabled;

    public JsonCache(StringRedisTemplate redis, ObjectMapper mapper,
                     @Value("${app.cache.enabled:true}") boolean enabled) {
        this.redis = redis;
        this.mapper = mapper;
        this.enabled = enabled;
    }

    /** 命中返回对象，未命中或 Redis 出错都返回 null（调用方据此回源查库） */
    public <T> T get(String key, TypeReference<T> type) {
        if (!enabled) {
            return null;
        }
        try {
            String json = redis.opsForValue().get(key);
            if (json == null) {
                return null;
            }
            return mapper.readValue(json, type);
        } catch (Exception e) {
            // 序列化/连接问题都不应该让请求失败：记一条日志，降级为未命中
            log.warn("缓存读取失败，降级查库 key={} err={}", key, e.toString());
            return null;
        }
    }

    public void put(String key, Object value, Duration ttl) {
        if (!enabled) {
            return;
        }
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(value), ttl);
        } catch (Exception e) {
            log.warn("缓存写入失败（不影响主流程） key={} err={}", key, e.toString());
        }
    }

    /** 数据变了就把缓存删掉（写后失效），而不是去改缓存里的值 */
    public void evict(String key) {
        if (!enabled) {
            return;
        }
        try {
            redis.delete(key);
        } catch (Exception e) {
            log.warn("缓存删除失败 key={} err={}", key, e.toString());
        }
    }
}
