# 105. 从前序与中序遍历序列构造二叉树

## 思路

前序 = 「根 · 左 · 右」，中序 = 「左 · 根 · 右」。所以：

1. **前序的第一个元素就是根**（当前子树范围的 `preorder[preL]`）
2. 在**中序**里找到这个根的下标 `k`
3. `k` 左边 `[inL, k-1]` 是左子树，右边 `[k+1, inR]` 是右子树
4. 左子树大小 `leftSize = k - inL` → 推出前序里左右两段的边界

```
leftSize = k - inL
左子树: build(preL + 1,            preL + leftSize,  inL,    k - 1)
右子树: build(preL + leftSize + 1,  preR,             k + 1,  inR)
```

**终止条件**：`preL > preR` → 区间为空 → `return null`。

## 关键坑

| 坑 | 说明 |
|---|---|
| `TreeNode root = preorder[preL];` | ❌ 右边是 `int`，左边要 `TreeNode` → 必须 `new TreeNode(preorder[preL])` |
| `preorder` / `inorder` 在 `build` 里拿不到 | 它们是 `buildTree` 的局部参数 → 存成**成员变量**（`this.preorder = preorder;`） |
| `private int[] preorder;` 写在方法里 | ❌ 方法内只能声明局部变量，`private` 成员变量必须写在**类里、方法外** |
| `map` 声明成 `buildTree` 的局部变量 | `build` 里看不见 → 提成成员变量；**且只在 `buildTree` 里填一次**（放 `build` 里会每层重建，O(n²)） |
| 先取值再判空 | 先 `new TreeNode(preorder[preL])` 再 `if (preL > preR)` → 空区间时下标越界。**判空必须放最前** |
| 递归返回值不接 | `root.left = build(...)` / `root.right = build(...)` 必须接回来，否则子树丢失（同 404 的 `sum += dfs(...)`） |
| 变量名不统一 | 声明叫 `map`、用的时候写 `index` → 编译不过。全方法统一一个名字 |

## 复杂度

- 时间 O(n)：建 map O(n) + 每个节点访问一次
- 空间 O(n)：map + 递归栈（最坏退化成链）

## 实测（本地 7 组全 PASS）

| preorder | inorder | 构造出的树（前序带 null 序列化） |
|---|---|---|
| [3,9,20,15,7] | [9,3,15,20,7] | 3,9,null,null,20,15,null,null,7,null,null |
| [1] | [1] | 1,null,null |
| [] | [] | null |
| [1,2,3] | [3,2,1] | 1,2,3,null,null,null,null（只有左链） |
| [1,2,3] | [1,2,3] | 1,null,2,null,3,null,null（只有右链） |
| [1,2] | [2,1] | 1,2,null,null,null |
| [1,2] | [1,2] | 1,null,2,null,null |

## 与 106（从中序与后序构造）的区别

- 后序的最后一个是根 → `root = postorder[postR]`
- 左子树大小同样 `k - inL`；但**右子树先切**：
  - 右 `build(postL + leftSize, postR - 1, k + 1, inR)`
  - 左 `build(postL, postL + leftSize - 1, inL, k - 1)`
- 其余（map、判空、接返回值）完全一样。

## 一句话记忆

> 前序定根、中序分左右；`leftSize = k - inL` 决定了四段边界。
