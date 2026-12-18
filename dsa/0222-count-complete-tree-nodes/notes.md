# 222. 完全二叉树的节点个数

https://leetcode.cn/problems/count-complete-tree-nodes/

## 思路：利用完全二叉树的性质，把「满的那棵」直接公式算掉

完全二叉树有两个事实（高度按「最左路径的节点数」算）：

1. 左右子树高度差**只能是 0 或 1**；
2. `leftH == rightH` → **左子树一定是满二叉树**；`leftH == rightH + 1` → **右子树一定是满二叉树**。

满二叉树节点数 = `2^h - 1`，所以满的那一侧不用递归，直接算；只递归另一侧：

```java
if (leftH == rightH) {
    return (1 << leftH) - 1 + 1 + countNodes(root.right);   // 左满
} else {
    return (1 << rightH) - 1 + 1 + countNodes(root.left);   // 右满
}
```

## 复杂度

| 版本 | 时间 | 空间 |
|---|---|---|
| 暴力 dfs 数点 | O(n) | O(h) |
| **本解（高度 + 只递归一边）** | **O(log²n)** | O(log n) 递归栈 |

**为什么是 O(log²n)**：
- `height()` 沿最左路径走，是 O(log n)；
- 每层只递归**一棵**子树（另一棵已公式算完），递归深度 O(log n)；
- 所以 每次调用 O(log n) × 递归 O(log n) 次 = **O(log²n)**。不是 O(n) —— 因为满的那半边一个节点都没访问。

## 化简（可读性）

`(1 << h) - 1 + 1` 就是 `1 << h`（满树节点数 + 根）。可写成：

```java
return (1 << leftH) + countNodes(root.right);   // 左满时
return (1 << rightH) + countNodes(root.left);   // 右满时
```

## 自测（10 组全过）

空树 / 单节点 / 满树 3、7、15 / 只有左孩子 / 完全二叉树 4、5、6、10 —— **10/10 PASS**（`_临时/t222/T222.java`，对照组是暴力 dfs）。
`else` 分支不需要再判断 `leftH == rightH + 1`：完全二叉树里它只能差 0 或 1，`!=` 即意味着差 1。

## 相关题
- 104 最大深度（模板同源，O(n)）
- 110 平衡二叉树（边递归边判）
- 515 找每层最大值（层序，下一题）