package org.example.springboot.common;

/**
 * Redis 缓存 key 的集中定义。
 *
 * <p>为什么单独放一个类：详情缓存的 key 被两个地方写（详情接口写入 / 下载接口失效 /
 * 管理员下架后失效）。如果各自写字符串字面量，改前缀时一定漏掉一处 ——
 * 那处漏掉的失效会让"下架了但作者还能看到旧状态"这类 bug 静默存在。
 *
 * <p>末尾的 :v1 是版本号：将来缓存结构变了，改版本号就能让旧 key 自然过期，
 * 不用去 Redis 里手动清理。
 */
public final class CacheKeys {

    /** 单条资料详情：prefix + id */
    public static final String DETAIL_PREFIX = "cache:doc:v1:";

    /** 分类列表：全站一份 */
    public static final String CATEGORY = "cache:categories:v1";

    private CacheKeys() {
    }

    public static String detail(int id) {
        return DETAIL_PREFIX + id;
    }
}
