# 112. 路径总和

## 一句话
往下传"**还差多少**"，到叶子时看"还差的是不是正好等于叶子自己"。

## 核心：一个语义定死，全程不改

```
f(node, remain) = 从 node 开始往下走，还要凑出 remain
                  （node 自己的值还没算进去）
```

| 位置 | 写什么 | 为什么 |
|---|---|---|
| 入口 | `f(root, targetSum)` | 还没进任何节点，还差 targetSum |
| 往下传 | `remain - node.val` | 当前节点的值用掉了 |
| 到叶子 | `remain == node.val` | 自己的值正好补上最后一格 |

## 两处真实踩过的坑

### ① 判空之前就取 `root.val` → NPE
```java
int remain = targetSum - root.val;   // ❌ root 为 null 时直接崩
if (root == null) return false;      // 这句永远走不到
```
实测 `hasPathSum(null, 0)` → `NullPointerException`。

### ② 语义前后不一致 → 值被扣两次
```java
int remain = targetSum - root.val;   // 入口扣了一次
...
return remain == node.val;           // 叶子又要求 remain 含 node.val → 语义冲突
```
同一个变量被当成两个意思用，怎么接都不对。
实测 `[1,2]` target=3 会返回 **false**（正确应 true）。

## 为什么 `||` 这行能返回 true

`1(2)`、target=3 的真实调用 trace：

```
→ f(node=1, remain=3)
  不是叶子，next = 3 - 1 = 2
    → f(node=2, remain=2)
    ← 是叶子，2 == 2 ? true          ← ① 叶子算出 true
      左边已经是 true → 短路，右边不执行
← return true || (短路) = true       ← ② || 接住  ③ return 往上传
```

**叶子产生 true，`||` 负责传递，`return` 负责上交。**

## 为什么"中途凑到"不算

`1(2(4))`、target=3：

```
→ f(1, 3)   next = 2
  → f(2, 2)  不是叶子！next = 0
    → f(4, 0) 叶子，0 == 4 ? false
  ← false || false = false
← false
```

走到 2 时 `1+2=3` 已经凑到了，但 **2 有孩子（不是叶子）→ 不算**。
这就是题目"到叶子"三个字的全部含义。

## 复杂度
- 时间 O(n)：每个节点最多访问一次（`||` 短路还可能更早停）
- 空间 O(h)：递归栈深度

## 实测（JDK 21，`_临时/t112/T112.java`）

| 输入 | target | 期望 | 结果 |
|---|---|---|---|
| `[]` | 0 | false | ✅ |
| `[1,2]` | 1 | false | ✅（中途凑到不算）|
| `[1,2]` | 3 | true | ✅ |
| `[1,2,3]` | 5 | false | ✅ |
| `[1,-2,-3,1,3,-2,null,-1]` | -1 | true | ✅ |

> 教训：我手写的用例里有一组 `target=-2` 期望 true 是**错的**（叶子路径和只有 -1/2/-4），是程序把出题人（我）纠正了。**测试用例本身也可能是错的。**

## 相关题
- **113 路径总和 II**：同样的语义，但要把**路径**收集起来（回溯：加入 → 递归 → 移除）
- **437 路径总和 III**：不限定从根开始，前缀和
- **257 二叉树的所有路径**：只收集路径，不判和

## 一句话记住
**往下传"还差多少"，叶子处做最后一次相等判断；`||` 把 true 一路传上去。**
