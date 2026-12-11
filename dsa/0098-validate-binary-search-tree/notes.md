# 98. 验证二叉搜索树

## 核心：BST ⟺ 中序序列严格递增
中序 = `左子树全部 → 根 → 右子树全部`。若真是 BST，"比我小的"全在前面、"比我大的"全在后面，
访问顺序自然是从小到大。反之，序列严格递增也意味着每棵子树都满足祖先约束。

## 根怎么跟右子树比？（这题最容易卡的点）
**根不主动比，是右子树里第一个被访问的节点回头跟根比。**
右子树第一个被访问的 = 它的最小值（中序一路向左）。访问到它时 `prev` 正好是根。

### trace：合法树 `5(2(1,4),6(,7))`
```
visit 1 prev=MIN  OK
visit 2 prev=1    OK
visit 4 prev=2    OK
visit 5 prev=4    OK
visit 6 prev=5    OK   ← ★ 根 5 vs 右子树最小值 6，在这一刻比较
visit 7 prev=6    OK   ← 递增传递：7 > 6 > 5
=> true
```

### trace：反例 `5(2(1,4),6(3,7))`
```
visit 1 prev=MIN  OK
visit 2 prev=1    OK
visit 4 prev=2    OK
visit 5 prev=4    OK
visit 3 prev=5    FAIL → false   ← ★ 3 在右子树里就必须 > 5
```

## 为什么 `prev` 必须是 `long`
`Integer.MIN_VALUE`(-2147483648) 是**合法节点值**。若 `prev` 用 int 的 MIN_VALUE 当初值，
遇到值恰好为 -2^31 的节点会判 `node.val <= prev` 为 true（误判 false）。
`Long.MIN_VALUE` 比任何 int 都小，任何 int 节点都 > 它。

## 为什么是 `<=` 而不是 `<`
BST 不允许重复值，`[1,1]` 必须返回 false。

## 只比父子为什么错
反例 `5(2,6(4,7))`：4 < 6 通过父子检查，但 4 在 5 的右子树里却 < 5。
**祖先约束被漏掉**。中序法靠"相邻递增"把祖先约束自动带下来了。

## 实测（8 组全 PASS）
`[2,1,3]`→true / `[5,1,4,null,null,3,6]`→false / `[1,1]`→false / `[Integer.MIN_VALUE]`→true /
空树→true / `[5,4,6,null,null,3,7]`→false / `5(2(1,4),6(3,7))`→false / `5(2(1,4),6(,7))`→true

## 我犯的错
| 错 | 原因 |
|---|---|
| `return ture` | 拼写 |
| `long.MIN_VALUE` | `long` 是基本类型没有字段，`MIN_VALUE` 在包装类 `Long` 上 |

## 复杂度
时间 O(n)（每个节点访问一次），空间 O(h)

## 相关题
94（中序）/ 230（第 k 小，中序第 k 个）/ 501（众数）/ 700（BST 查找）
