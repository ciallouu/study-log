# study-log · 从零到 Java 后端（2028 届）

> 一名大三学生的后端学习仓库：**一个已公网部署的完整项目 + 每天一道算法题的做题笔记 + 一份可复核的实验记录**。
> 目标岗位：Java 后端开发（2027 秋招）。所有内容均可运行、可复查，没有"跟着视频敲一遍"的代码。

---

## 在线项目（可直接打开）

**校园课程资料共享平台（campus-doc）** — <http://49.234.200.131>
测试账号 `test01` / `123456`（普通用户；管理员接口会返回 403，这是设计内行为）

| | |
|---|---|
| 技术栈 | Spring Boot 4.2 · MyBatis · MySQL 8 · Redis 7 · JWT · Nginx · systemd |
| 功能闭环 | 注册登录 → JWT 鉴权 → 角色鉴权 → 上传（四道校验）→ 检索（动态条件 + 稳定分页 + 我的上传）→ 下载（流式 + 计数 + 明细流水）→ 审核（管理员下架/恢复，作者可见不可下） |
| 部署形态 | 腾讯云 2C2G Ubuntu 24.04；Nginx 托管静态资源并反向代理 `/api`；systemd 托管、开机自启 |

**三个可复核的数字**（不是"感觉快了很多"）：

| 指标 | 无缓存 | 有缓存 |
|---|---|---|
| 同一接口 300 次请求的数据库 SELECT 次数 | 301 | **1** |
| 20 并发吞吐 | 1505 RPS | **1846 RPS（+22.6%）** |
| 详情页 Redis 命中数 | 0 | 300 |

> 口径说明：单次请求延迟差异只有 2ms 左右（客户端开销占大头），所以**不拿延迟当结论**——缓存救的是并发和数据库压力。详见 [`docs/项目A-缓存与压测记录.md`](docs/项目A-缓存与压测记录.md)。

---

## 这个仓库有什么

| 目录 | 内容 | 规模 |
|---|---|---|
| [`dsa/`](dsa/) | LeetCode 题解，每题 `Solution.java` + `notes.md`（思路 / 复杂度 / 踩的坑） | **48 题** |
| [`java/`](java/) | Java 基础练习：面向对象、单链表手写、图书服务、并发实验 | 55 个文件 |
| [`springboot/`](springboot/) | 项目 A 全部源码（后端 + 五个原生 HTML/JS 页面 + 34 条 JUnit/MockMvc 测试） | 51 个文件 |
| [`docs/`](docs/) | 实验记录、设计文档、部署手册、模板总表 | 16 篇 |
| [`deploy/`](deploy/) | Nginx 配置、systemd unit、数据库 DDL（**强制 LF**，见 `.gitattributes`） | 3 个文件 |

**累计**：105 次提交 / 约 52 天 / 约 139.7 小时（按素材本 progress 33 条累计）。

**测试与 CI**：34 条 JUnit/MockMvc 测试（visible 真值表 24 + MockMvc 安全状态 3 + JwtUtil 6 + context 1），GitHub Actions 在每次 push `main` 时自动运行（`.github/workflows/ci.yml`）；集成测试走 `test` profile + H2 内存库，不依赖本机被忽略的配置文件。

---

## 值得点开的 6 篇文档

| 文档 | 里面有什么 |
|---|---|
| [`docs/MySQL索引实验记录.md`](docs/MySQL索引实验记录.md) | **17 组 EXPLAIN 对照实验**：`key_len` 逐列推算、6 种索引失效场景、选择性阈值（45.8% 走全表扫 vs 1.4% 走 range）、`ORDER BY` 被索引消除 |
| [`docs/项目A-缓存与压测记录.md`](docs/项目A-缓存与压测记录.md) | Cache-Aside 落地 + 两轮压测 + **失败分支**（Redis 挂了降级为直查库）+ 怎么读这组数字 |
| [`docs/项目A-JWT认证链路.md`](docs/项目A-JWT认证链路.md) | 四层链路（造票/建门/验票/认人）+ 关键行号表 + 三关失败语义（401 两种 message 如何区分）+ 无状态的三条代价 |
| [`docs/并发实验记录.md`](docs/并发实验记录.md) | 可见性（循环 28.9 亿次没退出）、原子性（10 万次自增实际 29370）、`synchronized` vs `AtomicInteger` 实测耗时 |
| [`docs/项目A-部署手册.md`](docs/项目A-部署手册.md) | 首次部署 5 步、验收清单、10 行故障排查表、回退步骤 |
| [`docs/二叉树模板总表.md`](docs/二叉树模板总表.md) | 五组模板（一次遍历 / 递归求值 / 层序 / 结构变换 / 分治）+ 外挂谱系 + 每题三问答案，**刻意不写代码** |

---

## 我在这个项目里趟过的坑（挑 5 个）

1. **`package` 不等于 `clean package`**：删了源码但只跑 `package`，`target/` 里残留的 `.class` 照样打进 jar，路由删了还在。Maven 增量编译不做删除同步。
2. **`sudo` 只管紧跟的那一条命令**：`sudo mv x y && systemctl restart app` 只给前半句提权 → jar 换了、进程没换，公网还是旧版本。
3. **相对路径依赖进程 CWD**：`app.upload-dir=./uploads` 在 IDEA 里和 `java -jar` 下解析到不同目录，导致"上传成功、下载 404"。
4. **Nginx 静态资源正则抢走代理路径**：`location ~* \.(css|js)$` 的优先级高于普通前缀 `location /swagger-ui/`，Swagger 页面全白；代理路径要写 `^~`。
5. **HTML 没设 `Cache-Control`**：浏览器按"距 Last-Modified 的 10%"启发式缓存，改版上线后用户仍看旧页（普通 F5 不一定回源）。修法 `location ~* \.html$ { add_header Cache-Control "no-cache"; }`——但**同块内必须重复安全头**，因为 `add_header` 是覆盖而非继承。

共同点：**"我执行了命令"和"真的生效了"是两件事**，只能由冒烟数字定义。

---

## 技术栈现状（不自夸，只列能讲的）

**能写、能讲清原理**：Java 17/21、Spring Boot、MyBatis（手写 XML 动态 SQL）、JdbcTemplate、JWT（jjwt 0.12）、BCrypt、拦截器与自定义注解鉴权、MySQL（索引/EXPLAIN/事务）、Redis（Cache-Aside、TTL、降级）、Nginx（静态托管 + 反向代理）、systemd、Git。

**用过 AI 编程工具做实际开发**：Claude / GPT 类模型辅助设计评审、代码 review 与文档生成；Cursor / Qoder 这类 AI IDE 了解用法与边界（能判断生成结果对不对，而不是盲抄）。

**在学**：八股（JVM / 集合 / 并发 / 网络）、二叉树与 DP 等题型。

---

## 记录规范

- 算法题 **AC 之后**才入库，`notes.md` 必须写思路、复杂度、踩的坑
- commit message：`feat(dsa): 704 二分查找` / `fix(a): 修正 401 分流` / `docs: 补充部署手册`
- 跟着视频敲的练习、跑不通的代码，**不入库**
- 敏感配置（数据库口令、JWT 密钥）一律走 `application-local.properties`，已被 `.gitignore` 忽略

---

_最后更新：2026-12-26_
