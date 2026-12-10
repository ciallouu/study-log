# 104. 二叉树的最大深度

https://leetcode.cn/problems/maximum-depth-of-binary-tree/

求从根到最远叶子的节点数（根算 1 层）。

## 核心：递归定义，不需要辅助方法

```java
if (root == null) return 0;                       // 空树深度 0
int left  = maxDepth(root.left);                  // 左边有多深
int right = maxDepth(root.right);                 // 右边有多深
return Math.max(left, right) + 1;                 // 取大的，再加自己这一层
```

**关键认知：递归本身就是"循环"。** 不需要再写一个 `getDepth` 用 while 去数——`maxDepth(root.left)` 这句话已经把整棵左子树的高度算完了。

## 我第一版为什么错（三处，逐条）

```java
int left = getDepth(root.left);          // ①
int getDepth(TreeNode node) { ... }      // ② Java 不允许在方法里定义方法（编译错）
    while (node.left != null || node.right != null) {
        total += 1;                      // ③ node 永远不变 → 死循环
    }
```

1. **Java 不能在方法内部再定义方法**（可以写内部类/静态方法，但这里根本不需要）。
2. `max(...)` 要写成 `Math.max(...)`（`Math` 在 `java.lang`，不用 import 但要用类名）。
3. `getDepth` 里的 while 没有推进 `node`，即使能编译也是死循环——**深度不是"数循环次数"数出来的**。

## 复杂度

| 项 | 值 | 理由 |
|---|---|---|
| 时间 | O(n) | 每个节点算一次 |
| 空间 | O(h) | 递归栈 = 树高 |

## 判据（我本地实测）

| 用例 | 深度 |
|---|---|
| 空树 | 0 |
| 单节点 | 1 |
| `4(2,7,1,3,6,9)` | 3 |
| 左斜链 4 层 | 4 |
| 满二叉树 7 节点 | 3 |
| **10 万层左斜链** | **StackOverflowError**（递归的物理边界：线程栈默认约 1MB） |

最后一行是"为什么要有迭代版"的原因，和 144/94/145/102 的实测一致。

## 一句话总结

**树的题几乎都是同一个模板**：`空树返回什么` + `左右各自递归` + `把两个结果合成答案`。
226 是"交换"、104 是"取 max 再 +1"、102 是"按层收集"，模板一样，只是"合成"那一步不同。

## 相关题

- 111 最小深度（注意：单边为空的节点不能直接取 min）
- 110 平衡二叉树（边递归边判）
- 543 二叉树的直径（深度 + 左右和取 max）
