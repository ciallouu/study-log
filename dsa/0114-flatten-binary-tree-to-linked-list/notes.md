# 114. 二叉树展开为链表

https://leetcode.cn/problems/flatten-binary-tree-to-linked-list/

## 思路：前序收集 → 原地串链

1. 前序遍历（根 → 左 → 右）把所有节点收进 `List<TreeNode> order`
2. 按 `order` 的顺序，把每个节点 `left = null`，`right` 指向下一个；最后一个 `right = null`

```java
dfsCollect(root);
int n = order.size();
for (int i = 0; i < n; i++) {
    TreeNode cur = order.get(i);
    cur.left  = null;
    cur.right = (i == n - 1) ? null : order.get(i + 1);
}
```

**关键一句**：改的是 `order` 里取出的**原节点对象**，所以是"原地"改树；`root` 变量不用动（它就是第一个元素）。

## 坑（都是这次自己踩的）

| 坑 | 报错 | 修法 |
|---|---|---|
| 变量名 `List` 首字母大写 | `cannot find symbol: list` | 变量名全小写，别和类型 `List` 重 |
| List 叫 `nodes`，方法参数叫 `node` | `cannot find symbol: size()` / `package nodes does not exist` | 两个名字要拉开距离，改用 `order` |
| `new nodes.get(i)` | `package nodes does not exist` | `get` 是方法调用，不写 `new` |
| 最后一个节点不置空 `right` | 链尾留旧指针 | `i == n-1 ? null : order.get(i+1)` |
| 空树 | `size() == 0` 时循环不执行 → 安全 | 不用特判 |

## 复杂度

- 时间 **O(n)**：收集一次 + 串一次
- 空间 **O(n)**：`order`（这是直观版；题目要求原地，其实允许额外 O(n) 空间也能过）

## 进阶（可选，O(1) 额外空间）

后序递归：先展开左右子树，再把"左子树链尾"接到右子树前面，最后把左子树挪到右边。

## 实测（本地 5 组，全 PASS）

| 用例 | 输出 | left 全空 |
|---|---|---|
| `[1,2,5,3,4,null,6]` | `1->2->3->4->5->6` | ✅ |
| 单节点 `[1]` | `1` | ✅ |
| 空 `[]` | 空 | ✅ |
| 左链 `[1,2,3]` | `1->2->3` | ✅ |
| 右链 `[1,null,2,null,3]` | `1->2->3` | ✅ |

## 一句话记忆

**"前序收、按序串、左清空、尾置空"**。