# 项目 B · 慢 SQL 专题（EXPLAIN 对照实验）

> 日期：2026-12-15 ~ 2026-12-16　｜　环境：本地 MySQL 8.3（dev）｜表：`document_bench`
> 目的：给列表 / 详情 / 下载 / 分页 total 四条真实查询各做一次执行计划对照，产出可复数的优化数字。

## 1. 问题与目标

上一轮索引实验（见 `MySQL索引实验记录.md`，17 组对照）验证了**最左前缀、前置 % 失效、范围条件后列失效**。
本实验把这些结论落到**本项目真实查询**上，回答四个问题：

1. 列表：`分类`、`模糊标题`、`分类+标题` 分别怎么走？
2. 详情：按主键查，是不是 O(1)？
3. 下载计数：`UPDATE ... download_count = download_count + 1 WHERE id=?` 走不走索引？
4. 分页 total：`COUNT(*)` 能不能免回表？

## 2. 环境与数据

- 表 `document_bench`：与 `document` **同结构同索引**（`CREATE TABLE document_bench LIKE document`），灌 **3000 行**（`WITH RECURSIVE` 生成，`ANALYZE TABLE` 后统计信息更新）
- 真表 `document` 只有 4 行，EXPLAIN 没有说服力，所以用影子表；不污染真表
- 工具：`mysql -u dev -p****** campus_doc -e "EXPLAIN ..."`

## 3. 实验一：列表查询

### 三条对照

| 组 | 查询（`WHERE`） | type | key | key_len | rows | filtered | Extra |
|---|---|---|---|---|---|---|---|
| 1 | `category_id=2` | `ref` | `idx_category_time` | 4 | 750 | 100.00 | `Backward index scan` |
| 2 | `title LIKE '%资料_1%'` | `ALL` | NULL | NULL | 3058 | 11.11 | `Using where; Using filesort` |
| 3 | `category_id=2 AND title LIKE '%资料_1%'` | `ref` | `idx_category_time` | 4 | 750 | 11.11 | `Using where; Backward index scan` |

（均带 `ORDER BY created_at DESC, id DESC LIMIT 0,10`）

### 两组对照（为什么是"它"的功劳）

| 对照 | 改动 | 结果 | 说明 |
|---|---|---|---|
| 4 | `IGNORE INDEX(idx_category_time, idx_category_status)` | `ALL`；`Using where; Using filesort` | 去掉索引后：全表扫 + 排序，**证明第 1 组的"免排序"确实来自索引** |
| 5 | `ORDER BY created_at ASC, id ASC` | `ref`；`idx_category_time`；Extra 空 | 方向与索引一致 → 正向扫；第 1 组是 `DESC` → 反向扫（`Backward index scan`） |

### 怎么读

- **组 1**：`category_id=2` 在索引里有 750 行（`rows=750`）；`ORDER BY created_at DESC` 直接顺索引倒着读 → **排序被索引吃掉**（`Backward index scan`），`filtered=100.00`（WHERE 已全满足）
- **组 2**：`title` 不在索引里，且前置 `%` 无法定位 → 全表 3058 行 + `filesort`
- **组 3**：用索引定位 750 行（`key_len=4` 只算 `category_id` 一列）；`title` 回表后过滤（`filtered=11.11` 是优化器对 `LIKE '%x%'` 的默认估算 1/9）；**排序仍然被索引免了**
- **组 5 反向验证**：`DESC` 才需要倒着扫，`ASC` 不用——`Backward index scan` 是“方向相反”的标志，不是问题

## 4. 实验二：详情 / 下载计数 / 分页 total

| 查询 | type | key | key_len | rows | filtered | Extra |
|---|---|---|---|---|---|---|
| 详情：`WHERE id=1`（11 列全查） | `const` | PRIMARY | 4 | 1 | 100.00 | NULL |
| 下载计数：`UPDATE ... WHERE id=1` | `range` | PRIMARY | 4 | 1 | 100.00 | `Using where` |
| 分页 total：`COUNT(*) WHERE category_id=2` | `ref` | `idx_category_status` | 4 | 750 | 100.00 | **`Using index`** |

**读出来三件事**：

1. **详情查主键 = `const`**：等值 + 唯一索引 → 最多一行 → `rows=1`，O(1)。符合预期。
2. **`UPDATE` 的 `type` 是 `range` 不是 `const`**：`UPDATE` 按“扫描待更新行”的方式走（`select_type=UPDATE`），主键定位后 `rows=1` 仍只扫 1 行；`Using where` 指还需按 WHERE 条件确认。
3. **`COUNT(*)` 出现 `Using index` = 覆盖索引**：`COUNT(*)` 只需要“有多少行”，在 `idx_category_status`/`idx_category_time` 里就能数完，**不回表**。
   - 它选了 `idx_category_status` 而不是 `idx_category_time`——因为 **没有 ORDER BY**，两个索引都能覆盖，优化器挑第一个；**索引的选择要看查询形态，不是"哪个索引新"**。

## 4.5 实验三：真实列表 SQL 的 4 组（2026-12-22 补测）

> 起因：外部评审指出——前两组用的是"简化 SQL"，真实列表 SQL 在普通用户视角下带 **OR 可见性条件** `(audit_status = 1 OR uploader_id = ?)`；管理员不加该条件；`categoryId` 可选。不补测就等于拿"没有 OR 的 SQL"证明"索引有用"。

**数据**：`document_bench` 3000 行，`audit_status` 改成混合（2700 通过 / 300 下架），`viewer=3`；SQL 为真实列表形态（`ORDER BY created_at DESC, id DESC LIMIT 0,10`）。

| 组 | 身份 | categoryId | type | key | key_len | rows | filtered | Extra |
|---|---|---|---|---|---|---|---|---|
| A1 | 管理员 | 无 | `ALL` | NULL | – | 3058 | 100.00 | `Using filesort` |
| A2 | 管理员 | 2 | `ref` | `idx_category_time` | 4 | 750 | 100.00 | `Backward index scan` |
| A3 | 普通用户（viewer=3） | 无 | `ALL` | NULL（possible: `idx_uploader_time`，**没选**） | – | 3058 | 25.00 | `Using where; Using filesort` |
| A4 | 普通用户（viewer=3） | 2 | `ref` | `idx_category_time` | 4 | 750 | 19.00 | `Using where; Backward index scan` |

`EXPLAIN ANALYZE` 实测（3000 行）：
- A3：Table scan 3000 → Filter 2800 行 → Sort → limit 10：**1.36 ms**
- A4：Index lookup `idx_category_time` (reverse) → filter 取到 10 条即停：**0.275 ms**
- A2：**0.05 ms**；total `COUNT(*)`（A4 条件）：走 `idx_category_status` 覆盖扫描，0.56 ms

**读出来的四件事**：
1. **OR 条件让优化器放弃索引**：`audit_status=1 OR uploader_id=3` 是"跨两个索引的 OR"，只能全表扫 + `filesort`（A3）——评审这句话是对的。
2. **分类条件仍能定位 + 免排序**（A4）：`key_len=4` 只用 `category_id`；`filtered=19.00` 说明 OR 只能在回表后过滤。
3. **管理员无分类也 filesort**（A1）：`ORDER BY created_at DESC, id DESC` 没有 `(created_at, id)` 索引可顺。
4. 现阶段数据量小（线上 `document` 10 条）→ A3 的 1.36 ms 无感；**结论写进文档，但不为此加索引/改查询**（避免为 3000 行影子表做过度设计）。

### 删 `idx_title`（2026-12-22 本地已删；2026-12-25 线上已删）

- 依据：前置 `%` 的 `LIKE` 用不上 B+ 树索引（实验一组 2 已证明 `ALL`），该索引在任何真实查询都不会被选中，却要承担每次写入的维护成本。
- 本地执行：`DROP INDEX idx_title ON document; DROP INDEX idx_title ON document_bench;`，并同步改 `deploy/sql/campus_doc_schema.sql`。
- 删后重测：A2/A3 执行计划完全不变；`title LIKE '%资料_1%'` 仍为 `ALL`（3000 行，实测 4.51 ms）→ 反证该索引确实无用。
- **线上执行（2026-12-25 11:26）**：线上 MySQL 8.0.46，删除前 `document` 实测 10 行；先备份到服务器 `/var/backups/campus-doc/campus_doc-before-drop-idx_title-20261225.sql`（8035 字节，root:root 600，SHA-256 前缀 `6985cea6e41d6c10`，备份内含 `KEY idx_title (title)`，mysqldump 正常结束）。
- 执行 `ALTER TABLE document DROP INDEX idx_title;` 成功；复核剩余索引为 `PRIMARY(id)`、`idx_category_status(category_id,audit_status)`、`idx_category_time(category_id,created_at)`、`idx_uploader_time(uploader_id,created_at)`，`idx_title` 已消失；行数仍 10，`campus-doc` 服务 active，公网首页 HTTP 200。
- 本次只收尾线上删除与核对，**未重测线上 4 组 EXPLAIN**；A1–A4 数字仍是 12-22 本地 `document_bench` 3000 行的实验结果。

## 5. 结论（可直接写进面试/报告）

1. **索引不只管“找”，还管“排”**：`Backward index scan` 是好事——排序被索引吃掉，没有 `filesort`。
2. **前置 `%` 的 LIKE 用不上 B+ 树索引**（开头未知，没法二分定位）；但同一条 SQL 里别的等值条件仍能用索引，索引仍能服务“定位 + 排序”，只是该 LIKE 得回表过滤。
3. **`key_len` 只统计“用于定位的列”**：组 1、3 都是 `4`（INT UNSIGNED），`created_at`（5 字节）没进——它只是排序列，不是等值条件。
4. **`filtered` 是估算**：`LIKE '%%'` 默认 1/9 ≈ 11.11%；真实选择率要用 `EXPLAIN ANALYZE` 或 `SHOW STATUS LIKE 'Handler_read%'` 看。
5. **详情查主键 O(1)；COUNT 走覆盖索引不回表**：主键查询和 total 都不该是瓶颈；**列表页的瓶颈只在 `title LIKE` 那一条**。

## 6. 局限与后续

- 结论基于**本地影子表 3000 行**；线上 `document` 10 条（2026-12-25 实测），数量级不同 → **不能直接拿本地 rows 说线上快慢**，只能证明“执行计划形态”一致。
- 3000 行太小，优化器的选择可能不稳定（`idx_category_status` vs `idx_category_time` 谁被选，取决于统计信息）。
- **未做**：全文索引（`FULLTEXT` + `ngram`）对 `LIKE '%x%'` 的替代；窗口函数分页替代 `LIMIT offset`；`EXPLAIN ANALYZE` 实测耗时。
- **面试口径**：`EXPLAIN` 五列依次看 `type → key → key_len → rows → Extra`；能说出“为什么用/为什么没用索引”比背结论值钱。

## 7. 复现命令

```powershell
# 造影子表（3000 行）
$sql = "SET SESSION cte_max_recursion_depth=5000; CREATE TABLE document_bench LIKE document; INSERT INTO document_bench (...) WITH RECURSIVE seq AS (SELECT 1 n UNION ALL SELECT n+1 FROM seq WHERE n<3000) SELECT ... FROM seq; ANALYZE TABLE document_bench;"
```

（完整建数脚本见 `D:\yuan.aiAgent\_临时\bench-setup.sql`；跑完记得 `DROP TABLE document_bench` 清理）
