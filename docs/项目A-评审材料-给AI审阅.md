# 校园课程资料共享平台（campus-doc）—— 项目评审材料（供 AI 审阅）

> **这份文档是写给其他 AI 的。** 你可以把整篇粘给任意模型，让它以「资深后端工程师 / 校招面试官」的视角挑问题、评估成色。文档自带事实、代码要点、数字与已知缺口，不需要额外材料；愿意的话也可以对照 GitHub 源码：<https://github.com/Ciallouu/study-log>（`springboot/hello-springboot/`）。

---

## 0. 请你（评审者）回答的问题

1. 在下面所有技术决策里，**最值得质疑的 5 个**是哪些？分别的替代方案是什么、代价是什么？
2. 代码 / 设计里有哪些**真实缺陷或隐患**？按严重度排（P0 会出事 / P1 该修 / P2 锦上添花），每条给出触发场景。
3. **如果只有 10 小时**，最该补 / 改哪三件事？为什么是这三件？
4. 如果明天去面 Java 后端实习，**最可能被问倒的 5 个点**是什么？该怎么补答案？
5. 文档里的数字或口径，哪些**可能有水分、自欺或被夸大**？请直接点名。
6. 和同水平（大三、无实习、普通本科）的校招后端比，这份材料的**强项和短板**各是什么？
7. 有没有**为了"显得完整"而做多、做错**的地方？

输出格式建议：先给一段总评（≤150 字），再按「P0/P1/P2 问题表」「10 小时清单」「面试风险 5 条」「结论」四段展开。**不要客气，请直接指出问题。**

---

## 1. 项目一句话与边界

校园课程资料共享平台：学生上传 / 按「分类 + 关键字」检索 / 下载课程资料；管理员可下架 / 恢复资料；全站统一 JWT 鉴权，已部署公网。

- 在线：<http://49.234.200.131>（测试账号 `test01` / `123456`；管理员账号不公开）
- 规模：**12 个 REST 接口（其中 `/api/admin/ping` 是权限对照组、`/api/users` 与 `/api/admin/users` 重复，实质业务接口约 9 个）、4 张表、5 个索引、5 个前端页面（原生 JS）**
- 风格：**个人独立完成**；前后端分离；**单体 + 单库 + 单 Redis**，不做微服务
- 明确**不做**：在线预览、评论互动、全文检索、移动端原生 App、Spring Security 全家桶

## 2. 技术栈与版本

| 层 | 选型 |
|---|---|
| 语言 / 运行时 | Java 21，Spring Boot **4.2.0**（Spring Framework 7） |
| 持久层 | **MyBatis** 4.1.0（XML 动态 SQL）+ 保留 `UserDao`（JdbcTemplate）做方案对比 |
| 数据库 | MySQL 8（服务器 8.0.46，本地开发 8.3） |
| 缓存 | Redis 7.0.15（Cache-Aside，TTL 分级） |
| 认证 | 自研 `HandlerInterceptor` + `@RequireRole` + jjwt **0.12.6**（BCrypt 存密码） |
| 文档 | springdoc-openapi 3.2.1（Swagger UI 可在线调试） |
| 前端 | 原生 JS + `fetch`，无构建工具（`static/` 下 5 个页面 + `app.js`/`app.css`） |
| 部署 | 腾讯云轻量 2C2G / Ubuntu 24.04 / Nginx 1.24（80）+ systemd 托管 jar（8080 仅回环） |
| 部署地址 | `http://49.234.200.131`；MySQL/Redis 只监听 127.0.0.1 |

## 3. 接口清单

| 方法 | 路径 | 鉴权 | 说明 |
|---|---|---|---|
| POST | `/api/auth/register` | 免 | 注册；唯一索引兜并发，`DuplicateKeyException` → 409 |
| POST | `/api/auth/login` | 免 | 返回 `{token, username, role, expiresIn}`；两种失败统一文案防枚举 |
| GET | `/api/documents` | Bearer | 分页 + `categoryId` + `keyword`；只返回可见资料 |
| GET | `/api/documents/{id}` | Bearer | 详情；**不下发 `file_path`**；缓存命中也要做可见性判断 |
| GET | `/api/documents/mine` | Bearer | 我的上传（身份只认令牌里的 `ctx.userId`，客户端不可指定） |
| POST | `/api/documents/upload` | Bearer | multipart；四道校验 + UUID 落盘 + 写库 |
| GET | `/api/documents/{id}/download` | Bearer | 流式输出 + 中文文件名 + 计数 SQL 原子自增 |
| PATCH | `/api/admin/documents/{id}/audit` | 管理员 | 下架/恢复：请求体 `{status:0|1, reason}`；0=下架并记录原因，1=通过；成功后 evict 详情缓存 |
| GET | `/api/categories` | Bearer | 分类列表（Redis 缓存）；拦截器只排除 `/api/auth/**`，**不是免鉴权** |
| GET | `/api/users`、`/api/admin/users` | **管理员** / 管理员 | 用户列表（不含口令哈希；`/api/users` 返回 DTO：id/username/role/createdAt，**不含 phone**） |
| GET | `/api/admin/ping` | 管理员 | 权限注解对照组 |

错误统一 `{"code": 状态码, "message": "描述"}`；状态码语义：**401=不知道你是谁（两种 message），403=知道你是谁但权限不足，404=路径/资源不存在，409=用户名冲突，413=上传超限，415=媒体类型不支持，405/406/400 均有映射；500 只在真正未预期异常时出现，生产环境 message 脱敏。**

## 4. 数据模型（4 表 / 5 索引）

- `user`：`id`、`username`（唯一 `uk_username`）、`password_hash`（BCrypt 60 字符）、`role`（1 普通 / 2 管理员）、`phone`、`created_at`
- `category`：`id`、`name`（唯一 `uk_name`）、`sort_order`、`created_at`
- `document`：`id`、`title`(128)、`original_name`(255)、`category_id`、`uploader_id`、`file_path`(255 相对路径)、`file_size`(BIGINT UNSIGNED)、`file_type`(16 白名单依据)、`audit_status`（**0=已下架 / 1=已通过，上传即通过**；schema 注释里的"0=待审核"是早期预留，未启用多级审核）、`audit_reason`、`download_count`(INT UNSIGNED 默认 0)、`created_at`
  - 索引：`idx_category_time(category_id, created_at)`、`idx_category_status(category_id, audit_status)`、`idx_uploader_time(uploader_id, created_at)`、主键 `id`（`idx_title` 已于 2026-12-22 删除：前置 `%` 用不上）
- `download_record`：`id`、`document_id`(`idx_doc`)、`user_id` + `created_at`(`idx_user_time`)
- 核心判断：计数（`document.download_count`）用于展示、明细（`download_record`）用于统计与去重；分类独立成表是为了运营可新增。

## 5. 关键实现（评审重点）

### 5.1 认证：四层 + 单一职责
`AuthService.login`（校验 → `JwtUtil.createToken`，**不写库、不建 session**）→ `WebMvcConfig.addInterceptors` 只"挂号"（`addPathPatterns("/api/**")` + `excludePathPatterns("/api/auth/**")`）→ `JwtInterceptor.preHandle` 三关：
1. 头名 `Authorization`（大小写不敏感），必须 `Bearer ` 开头，否则 401「未登录或凭证缺失」；
2. `substring(7)` → `JwtUtil.parse` 验签 + 过期，异常 → 401「凭证无效或已过期」；
3. 认人：`request.setAttribute("ctx.userId"/"ctx.username"/"ctx.role", ...)`；`@RequireRole` 用 `handler instanceof HandlerMethod` 反射读方法/类注解，角色不足 403「无权限：需要角色 2，当前角色 1」。
- `JwtInterceptor` 是 **Spring 单例 Bean**，**绝不存请求级状态**（否则串号）；`@RequestAttribute` 的 key 是字符串，**编译期不校验**（曾写错多一个空格 → 运行时 500）。
- 已知缺口见 §7。

### 5.2 上传：先落盘后写库 + 补偿
四道校验全部在落盘前：`file.isEmpty()` → `title.trim()` 非空且 ≤128 → 扩展名白名单（pdf/doc/docx/ppt/pptx/txt/md/zip）→ ≤10MB（另配 `spring.servlet.multipart.max-file-size=10MB`、`max-request-size=12MB`，Nginx 侧 `client_max_body_size 12m` 两层对齐）。
落盘：`uploads/年/月/日/<uuid>.<ext>`；DB 只存相对路径；`original_name` 存原始名供下载还原。
顺序：**先写盘、再 insert**；`catch` 里 `Files.deleteIfExists(target)` 做补偿。理由：失败方向决定坏状态是否可见——"库里有记录、磁盘无文件"是用户可见故障（点下载报错），"磁盘有文件、库里无记录"是不可见垃圾，可事后清理。
其它：下载用 `ResponseEntity<Resource>` 流式输出（4KB 缓冲），文件名 `URLEncoder` 编码 + `Content-Disposition`；计数用 `UPDATE ... SET download_count = download_count + 1`（SQL 原子），下载先 `Files.exists` 再判断 404。

### 5.3 缓存：Cache-Aside，异常全降级
- 分类列表 `cache:categories:v1`（TTL 10min）；详情 `cache:doc:v1:{id}`（TTL 5min，下载计数后 `evict` 删除，不改缓存）
- `JsonCache` 的 get/put/evict **全部 catch → 当作未命中 / 忽略**：Redis 挂了只降速，不 500
- 详情缓存里带了 `auditStatus` / `uploaderId`，**命中缓存时仍做可见性判断**（否则下架后缓存还能看——已修）
- 穿透 / 击穿 / 雪崩：目前只有降级；**没有缓存空值、没有 TTL 抖动、没有互斥重建**（已知缺口）

### 5.4 查询：动态条件 + 稳定分页
- `WHERE 1=1` + `<if>`（`categoryId`、`uploaderId`、`keyword`、`audit_status`）；`countSearch` 与 `search` **共用同一套条件**（否则总数与列表对不上）
- `ORDER BY created_at DESC, id DESC`（`created_at` 不唯一 → 同秒行顺序不定 → 翻页重复/遗漏）
- 参数钳位：`page<1→1`、`size>50→50`；`LIMIT #{offset}, #{size}`

### 5.5 索引与慢 SQL：6 组 EXPLAIN 对照（见 `docs/项目B-慢SQL专题.md`）
核心结论：
- `category_id=?` → `ref/idx_category_time/key_len=4/rows≈750/Backward index scan`（索引也承担排序）
- `title LIKE '%关键字%'` → `ALL/rows=3058/Using filesort`（**在 3000 行影子表 `document_bench` 上测的**；前置 `%` 用不上 B+ 树；真表 807 行全表扫毫秒级，**评估后暂不建全文索引**）
- 两者并存 → `ref/idx_category_time/key_len=4`（只吃 category，title 回表过滤，`filtered` 是估算值——LIKE 默认 1/9 = 11.11%；真实选择率要看 `EXPLAIN ANALYZE`）
- `COUNT(*)` 场景：`Using index` 覆盖索引；`ORDER BY created_at DESC` 时 `using index` 消失（需要回表）
- **`key_len` 逐列推算**（INT=4/TINYINT=1/DATETIME=5/VARCHAR(128) utf8mb4=514）；最左前缀；范围后列失效；`Using filesort` vs `Backward index scan`

### 5.6 审核与可见性（最近新增，最容易有漏洞的地方）
- `audit_status`：**1=通过（上传即通过），0=下架**；`visible(auditStatus, uploaderId, viewerId, isAdmin)` = `isAdmin || (auditStatus != null && auditStatus == 1) || (uploaderId != null && uploaderId == viewerId)`（**默认拒绝：null/其他未知状态不公开；作者始终可见，但已下架的作者不能下载**）
- 列表（`search`）的 SQL 可见性条件：`AND (audit_status = 1 OR uploader_id = #{viewerId} OR #{isAdmin} = 1)`（实际由 mapper 参数驱动，管理员不过滤）
- 详情、下载、缓存命中三条路径都调用 `visible(...)`；缓存命中后仍用 `findAuthById` 查库判权并刷新缓存里的审核字段，不信任缓存中的旧 `auditStatus`
- 管理员操作接口：`PATCH /api/admin/documents/{id}/audit`（`@RequireRole(2)`），`status` 只能 0/1 否则 400；成功后**主动 `cache.evict(CacheKeys.detail(id))`**，避免 5 分钟内作者仍从缓存看到旧状态；前端详情页对管理员显示「下架/恢复」按钮
- 残留风险：下载的 403 判断（`auditStatus==0 && !admin`）与 `visible(...)` 两处逻辑并存，规则若改要同步两处；`download_record` 明细写入与计数自增不在同一事务；`audit_reason` 目前只写不参与业务判断

### 5.7 部署
- Nginx：`/var/www/campus-doc` 托管静态（`/`、`*.html`），`location ^~ /api/` 反代 `127.0.0.1:8080`（**必须 `^~`，否则 `~* \.(css|js)$` 会抢走 `/swagger-ui/*.js` → 白屏**），`location ^~ /swagger-ui/`；`client_max_body_size 12m`；gzip；`expires 7d` + `Cache-Control: no-cache`（HTML）；三个安全头（`X-Content-Type-Options: nosniff`、`X-Frame-Options: SAMEORIGIN`、`Referrer-Policy: no-referrer-when-downgrade`）；只放行 80，8080 收回内网
- systemd：`User=ubuntu`、`WorkingDirectory=/opt/campus-doc`、`ExecStart=/usr/bin/java -Xmx512m -jar /opt/campus-doc/campus-doc.jar`、`SuccessExitStatus=143`、`Restart=on-failure` → **reboot 后 24 秒自愈**
- 部署踩坑（面试可讲）：①改代码只 Build 不 Stop/Start → 跑旧字节码 ②换 jar 没 `systemctl restart`（`Main PID` 未变）③只 `package` 不 `clean package` → `target\classes` 残留 `.class` 照样进 jar。**结论："部署完成"只能由冒烟数字定义（401/404/200/接口数）。**
- 一个真实事故：`systemctl reload nginx` 后 `X-Content-Type-Options` 没生效（实际只有 restart 才生效）→ 记入踩坑

## 6. 可复核数字（请评审者判断可信度）

| 数字 | 来源 / 怎么测的 |
|---|---|
| `Com_select` **301 → 1**（300 次请求） | Redis `INFO stats` / MySQL `Com_select` 前后差；缓存关闭 301、开启 1 |
| 20 并发吞吐 **1505 → 1846 RPS（+22.6%）** | 本地压测脚本（每请求新建进程，客户端开销大——所以**不拿单次延迟 2ms 说事**） |
| `key_len=4`（`idx_category_time` 只命中 `category_id` 一列 = 4 字节；**不是 9**——`key_len=9` 是早期带 `created_at` 范围条件的旧实验，列表查询没有该条件） | `EXPLAIN` 列表查询 |
| 807 条 → 清理后 **7 条** 真数据 | 早期实验假数据 804 条已备份并删除 |
| 重启 24 秒自愈 | `sudo reboot` 后 `systemctl status` 的 `Active: since ...` |
| 86 次提交 / 28 天（截至 2026-12-18） | GitHub 公开仓库可查 |
| 算法 42 题 | `dsa/` 目录每题目录含 `Solution.java` + `notes.md` |

自认**可能被高估/需要打问号**的点：+22.6% 是本地压测、样本小且客户端开销干扰；"301→1"是单接口单轮实测；"12 个接口"里含 2 个管理类与 1 个对照 ping；"5 个索引"里有 1 个是 `idx_title`（实际前置 `%` 用不上——**已于 2026-12-22 删除，剩 4 个**）。

## 7. 已知缺口（诚实清单）

1. JWT **不能主动注销**（无 Redis 黑名单 / refresh token；过期 120 分钟）
2. token 存 `localStorage`，有 XSS 面（选它是权衡，非不知）
3. 上传未做「normalize 后必须以 uploads 开头」的前缀校验（纵深防御）
4. 标题模糊查询全表扫，无全文索引
5. 无监控 / 告警 / 限流；无自动化测试（只有手工 smoke + 本地压测脚本）
6. 缓存穿透/击穿/雪崩只有降级，无空值缓存 / TTL 抖动 / 互斥重建
8. `download_record` 明细表写入与计数自增不是同一事务（无强一致）
9. `categoryId` 未校验存在性（不存在的分类返回空列表 200）
10. 管理端只有"下架/恢复"，无审核理由流转、无操作日志
11. `User` 的密码哈希靠 `@JsonIgnore` 防护，`toString()`/日志仍可能泄露

## 8. 设计取舍表（请评审者挑战）

| 决策 | 选定 | 代价 / 被否方案 |
|---|---|---|
| 认证 | 自研拦截器 + `@RequireRole` | 不选 Spring Security（重、黑盒；但缺 OAuth2 等标准能力） |
| 持久层 | MyBatis（XML） | 不选 JPA（动态 SQL 与 EXPLAIN 可控性优先；代价是手写 SQL 多） |
| 部署 | 单体 + 2C2G + Nginx + systemd | 不选微服务 / Docker / 云托管（成本与运维负担 > 收益） |
| 缓存 | Cache-Aside + 全异常降级 | 不选 Read-Through / 写穿透 / 双写（一致性复杂） |
| 上传失败态 | **先落盘后写库** + 补偿删除 | 不选先写库后落盘（"库有盘无"=用户可见故障） |
| 接口文档 | springdoc（代码注解生成 OpenAPI） | 不选手写文档（会与代码脱节；缺点是 multipart 需显式 `consumes`） |
| 前端 | 原生 JS，无框架 | 不选 Vue/React（项目规模小；代价是状态管理手写） |
| 权限模型 | role 数字等级（1/2） | 不选 RBAC 表（4 表已够；但无法细粒度资源授权） |

## 9. 请评审者特别注意（我自认薄弱的点）

- **认证/安全**：无登出、无刷新、无频率限制；`@RequestAttribute` 用字符串 key 无编译期校验；管理员只靠 role 数字。
- **数据一致性**：缓存与库、文件系统与库、计数与明细三处都存在不一致窗口，靠"方向选择"和 TTL 兜。
- **测试**：JUnit 5 目前只有 `JwtUtil` 6 个用例；`visible` 真值表仍是待补任务；其余靠手工 curl/Swagger 烟测，没有 CI。
- **性能**：压测是自己写的脚本，样本量小；`+22.6%` 的结论边界很窄。
- **复杂度**：单人项目为"可讲"而保留了 JdbcTemplate 的 `UserDao` 做对照，可能显得刻意。
- **文档与实际**：`audit_status` 的注释、报告里的旧口径与实际代码可能存在 1-2 处漂移（若发现请指出）。

---

**再次提醒：请不要给鼓励，直接给问题与优先级。** 你的目标是帮我找出：哪些技术决策站不住、哪些地方在面试会被问穿、接下来 10 小时应该改什么。

---

## 11. 评审材料已知更正（2026-12-18 自查，评审前先看这节）

- `GET /api/categories` **需要 Bearer**（拦截器只排除 `/api/auth/**`），此前写「免」有误。
- 列表查询的 `key_len` 是 **4**（只命中 `category_id`）；旧实验里的 9 来自带 `created_at` 条件，不要混用。
- `rows=3058` 来自 3000 行影子表 `document_bench`；真表 807 行（清理后 7 行）另论。
- `download_record` **有写无读**（`insertDownloadRecord` 存在于下载路径，但无读取接口）。
- `/api/users` 只需登录即可返回全站 `phone` 列——**已于 2026-12-18 修复**：加 `@RequireRole(2)`，返回 `UserView` record（id/username/role/createdAt，无 phone）。
- 详情接口缓存命中路径曾用缓存里的 `auditStatus` 判权（`DocumentController.java`），而 `JsonCache.evict` 吞异常 → 下架后若 evict 失败，5 分钟内旧缓存仍放行——**已于 2026-12-18 修复**：缓存命中后仍用 `findAuthById`（主键查 `audit_status/uploader_id/audit_reason`）判权并回填最新审核字段；`visible()` 的 `null` 改为默认拒绝（fail-closed）。
- 审核语义：`audit_status` 实际为 **0=下架 / 1=通过（上传即通过）**；设计文档里「0=待审核/2=驳回」是旧口径，属文档漂移。
- README 数字当时过期（35 题/76 提交/4 页/21 天），已按 42 题/86 提交/5 页/28 天 同步。
- 2026-12-22 清理无关文档并重写历史后，README 同步为 47 题 / 97 次提交 / 五个页面 / `springboot` 43 个文件 / `docs` 16 篇；学习天数与小时数沿用素材本口径。
