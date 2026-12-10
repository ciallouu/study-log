/**
 * 110. 平衡二叉树
 * https://leetcode.cn/problems/balanced-binary-tree/
 *
 * 定义：每个节点的左右子树高度差都不超过 1。
 * 注意是"每个节点"，不是只判根 —— 所以必须递归到全部节点。
 */
public class Solution {

    // ---------- 版本一：自顶向下（好写，但重复算高度）----------
    // 时间 O(n log n)，斜树退化为 O(n^2)；空间 O(h)
    public boolean isBalanced(TreeNode root) {
        if (root == null) return true;                                  // 基例：空树平衡

        int lh = height(root.left);
        int rh = height(root.right);

        if (Math.abs(lh - rh) > 1) return false;                         // 本层不平
        return isBalanced(root.left) && isBalanced(root.right);          // 子树也要都平（&& 短路）
    }

    private int height(TreeNode node) {
        if (node == null) return 0;
        return Math.max(height(node.left), height(node.right)) + 1;
    }

    // ---------- 版本二：自底向上一趟遍历（面试要的第二层）----------
    // 时间 O(n)，空间 O(h)；用 -1 当"不平衡"的哨兵
    public boolean isBalancedFast(TreeNode root) {
        return check(root) != -1;
    }

    private int check(TreeNode node) {
        if (node == null) return 0;                     // 空树：高度 0，且平衡

        int l = check(node.left);
        if (l == -1) return -1;                         // 左边已经坏了，右边不必再算

        int r = check(node.right);
        if (r == -1) return -1;

        if (Math.abs(l - r) > 1) return -1;             // 本层不平衡，哨兵往上抛

        return Math.max(l, r) + 1;                      // 正常：把高度报上去
    }

    static class TreeNode {
        int val; TreeNode left, right;
        TreeNode(int v) { val = v; }
    }
}
