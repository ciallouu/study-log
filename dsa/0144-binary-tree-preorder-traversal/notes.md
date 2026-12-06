# 144. 二叉树的前序遍历

https://leetcode.cn/problems/binary-tree-preorder-traversal/

## 思路一：递归（根 -> 左 -> 右）

模板三行，记住就够，后面 94/145/102 都是改这三行的顺序：

```java
res.add(node.val);
dfs(node.left, res);
dfs(node.right, res);
```

- 终止条件 `node == null` **必须写在第一行**：空节点既没有值可记，也不能继续往下递归。
- `res` 通过参数往下传，不能在每个 `dfs` 里 `new`（否则每次递归都新建一个 list，父层拿不到子层的结果）。

## 思路二：迭代（自己维护栈）

递归 = JVM 帮你维护调用栈；迭代 = 你自己 `new` 一个 `Deque` 当栈。

关键细节：**先 push 右、再 push 左**。因为栈是后进先出，后压的左孩子会先弹出，
才能得到「根 -> 左 -> 右」。

把这两行对调，输出就变成「根 -> 右 -> 左」（前序的镜像），不是倒序。

## 复杂度

| 版本 | 时间 | 空间 |
|---|---|---|
| 递归 | O(n) | O(h)，h = 树高（最坏退化成链时 O(n)） |
| 迭代 | O(n) | O(h)（栈里最多存一层） |

## 两个坑

**坑 1：递归会爆栈。** 每次调用压一个栈帧，线程栈默认约 1MB（`-Xss`），
大约几千到一万层就 `StackOverflowError`。

实测（本地 JDK 21，10 万层右斜树）：

```
递归 -> StackOverflowError 已复现
迭代 -> size=100000, 用时 21ms
```

**坑 2：`Deque` 不是「队列」的意思，是「双端队列」接口。**
- 当栈用：`push`(=`addFirst`) / `pop`(=`removeFirst`)
- 当队列用：`offer`(=`offerLast`) / `poll`(=`pollFirst`)
- 老的 `Stack` 类方法都带 `synchronized`，官方已建议用 `Deque` 替代。

## 与之相关的题

- 94 中序（迭代要「一路向左压栈」）
- 145 后序（最省事的写法是「根右左」再反转结果）
- 102 层序（换成队列，`offer` 子节点）