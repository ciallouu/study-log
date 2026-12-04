# 项目 A：Redis 缓存与压测记录

> 记录时间：2026-12-04　环境：本机（Windows）+ MySQL 8.3 + Redis 5.0.14.1（Windows 版）+ Spring Boot 4.2.0

## 1. 为什么这两个点值得缓存

| 接口 | 数据特征 | 缓存理由 |
|---|---|---|
| `GET /api/categories` | 4 行、几乎不变、每个页面都要拉 | 读多写极少，典型缓存对象 |
| `GET /api/documents/{id}` | 单行、被反复查看（列表→详情→返回列表） | 同一行短时间内被多次读 |

**没有缓存 `GET /api/documents`（列表）**：它的参数组合太多（categoryId × keyword × page × size），
缓存命中率会很低而维护成本高。这是"不是所有接口都该缓存"的真实取舍。

## 2. 设计：Cache-Aside + 写后失效

```
读：查缓存 → 命中直接返回
          → 未命中 → 查库 → 组装 → 回写缓存（带 TTL）
写：改完数据库 → 删除对应缓存（下次读自然回源）
```

- **为什么用"删除"而不是"更新缓存"**：更新缓存要先知道新值怎么算（等于再查一次库），
  而且并发下两个写者可能以错误顺序更新缓存；删除只保证"下次一定回源"，简单且不会不一致。
- **TTL 必须显式给**：分类 10 分钟、详情 5 分钟。没有 TTL 的缓存，一旦写错就永远错。
- **key 带版本号**（`cache:doc:v1:`）：将来返回结构变了，改成 v2 即可让旧缓存自然过期，不用手动清库。

代码位置：
- `src/main/java/org/example/springboot/common/JsonCache.java`（薄封装：get / put / evict + 全异常降级）
- `src/main/java/org/example/springboot/controller/CategoryController.java`（分类缓存）
- `src/main/java/org/example/springboot/controller/DocumentController.java`（详情缓存；`download()` 里计数 +1 后 `cache.evict(...)`）

## 3. 失败分支：Redis 挂了会怎样（实测过）

`JsonCache` 里所有 Redis 操作都被 try/catch 包住，异常只记一条 `warn` 日志并**返回 null（当作未命中）**。
所以 Redis 不可用时：

- 读接口仍然 200，只是每次都查库（性能降级，功能不降级）；
- 不会出现 500，也不会因为缓存问题导致业务不可用。

验证方式：停掉 `redis-server.exe` → 再请求 `/api/categories` 与 `/api/documents/1031` → 仍 200，
应用日志出现 `缓存读取失败，降级查库 key=...`。

## 4. 压测数据

### 4.1 第一轮：PowerShell `Invoke-WebRequest` 客户端

| 场景 | 平均耗时 | 吞吐 |
|---|---|---|
| 缓存开 / 详情 串行 300 次 | 11.30 ms | 88.5 QPS |
| 缓存关 / 详情 串行 300 次 | 12.32 ms | 81.1 QPS |
| 缓存开 / 分类 串行 300 次 | 9.09 ms | 110 QPS |
| 缓存关 / 分类 串行 300 次 | 11.95 ms | 83.6 QPS |
| 缓存开 / 详情 **20 并发 × 25** | 单 worker 9.03 ms | **1845.7 RPS** |
| 缓存关 / 详情 **20 并发 × 25** | 单 worker 11.75 ms | **1505.5 RPS** |

### 4.2 第二轮：`curl.exe` + 数据库计数器（客户端无关的硬证据）

| 场景 | 300 次请求平均耗时 | 数据库 `Com_select` 增量 | Redis `keyspace_hits` 增量 |
|---|---|---|---|
| 缓存开 | 34.79 ms | **1**（只有预热那一次） | **300** |
| 缓存关 | 36.79 ms | **301** | 0 |

## 5. 怎么读这两组数字（重要）

1. **延迟数字不可信，但趋势一致**：34 ms 里绝大部分是"每个请求新建一个 curl 进程"的客户端开销，
   服务端真实处理时间是毫秒级。所以"缓存开 34.79 vs 关 36.79"**不能**宣称"缓存快 2 ms"。
2. **数据库访问次数是干净证据**：300 次请求，缓存开时 SELECT 只多了 1 次，缓存关时多了 301 次。
   **这才是缓存真正省掉的东西**——把数据库从"每个请求一次查询"里解放出来。
3. **并发下差距最大**：20 并发时吞吐 1845 vs 1505 RPS（+22.6%）。原因很明确：
   无缓存时每个请求都要抢 Hikari 连接池的 10 个连接，缓存命中时根本不进数据库，连接池不再是瓶颈。
   **结论：缓存救的是并发，不是单次延迟。**

## 6. 面试口径（一句话版）

> 我给这个项目的分类和详情接口加了 Redis 缓存，用的是 Cache-Aside：读时回源回填、写后删除，
> 分类 TTL 10 分钟、详情 5 分钟。压测 300 次请求，数据库 SELECT 从 301 次降到 1 次，
> 20 并发下吞吐从 1505 提升到 1845 RPS。缓存失效时做了降级——Redis 挂了只是退回查库，
> 不会 500。我也没给列表接口加缓存，因为参数组合太多，命中率撑不起来。

## 7. 环境备忘

- Redis 安装位置：`D:\yuan.aiAgent\07-DSH与工具\redis\`
- 启动：`redis-server.exe --port 6379 --save "" --appendonly no`（本次为压测，不持久化）
- 客户端连接配置：`application-local.properties` 里 `spring.data.redis.host/port/timeout`
  （该文件被 `.gitignore` 忽略；服务器上默认值就是 `127.0.0.1:6379`，所以不配也能跑）
- 压测脚本：`D:\yuan.aiAgent\_临时\cache-test.ps1`（并发用）、`cache-test-v2.ps1`（数据库计数器）——
  **注意 `.ps1` 必须存成带 BOM 的 UTF-8，否则 PowerShell 5.1 按 GBK 解析会满屏乱码**
