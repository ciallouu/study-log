# 八股·MySQL MVCC（2026-12-18 学，12-21 复述 + 思维导图）

## 一句话
MVCC = 用「ReadView 快照 + undo log 版本链」实现**快照读不加锁**，让 RC/RR 两种隔离级别读到不同的一致性视图。

## 隐藏列（每行记录里）
| 列 | 含义 |
|---|---|
| DB_TRX_ID | 最后一次修改这行的事务 ID |
| DB_ROLL_PTR | 回滚指针，指向 undo log 里上一个版本 |
| DB_ROW_ID | 无主键时才有 |

## ReadView 四字段
- `creator_trx_id`：创建这个 ReadView 的事务 ID
- `m_ids`：生成时**活跃未提交**的事务 ID 列表
- `min_trx_id`：m_ids 的最小值
- `max_trx_id`：下一个要分配的 ID（快照之后开始的事务 ≥ 它）

## 可见性判定顺序（先内存比，不可见才去 undo log 找上一版本）
1. `trx_id == creator_trx_id` → 自己改的 → 可见
2. `trx_id < min_trx_id` → 已提交 → 可见
3. `trx_id >= max_trx_id` → 快照之后才开始 → 不可见
4. 介于 min 与 max 之间：在 `m_ids` 里 → 未提交 → 不可见；不在 → 已提交 → 可见

## RC vs RR
- RC（读已提交）：**每条 SELECT** 新建 ReadView
- RR（可重复读）：事务内**第一次 SELECT** 建一次，之后复用（所以多次查询结果相同）

## 四个隔离级别与 MVCC 的关系
- RU：不走 MVCC，直接脏读
- RC / RR：走 MVCC（快照读）
- 串行化：读加共享锁 S / 写加排他锁 X（加锁读），**不是表锁**（表锁是 MyISAM 的玩法）；不走快照读

## 易错点
1. 判可见性**不是查 undo log**，是拿 `DB_TRX_ID` 和 ReadView 的几个数字在内存里比；只有判到"不可见"才顺着 `DB_ROLL_PTR` 找上一个版本再比。
2. 串行化 ≠ 表锁；InnoDB 是行锁（+ 间隙锁 next-key lock）。
3. 隔离级别名字：读已提交 / 可重复读。