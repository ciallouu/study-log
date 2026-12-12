package dsa.path_sum;

/**
 * 112. 路径总和（Easy）
 *
 * 语义定死一次，全程不改：
 *   f(node, remain) = 从 node 开始往下走，还要凑出 remain
 *                     （node 自己的值还没算进去）
 *
 * 入口传 targetSum（不预先扣 root.val）；每往下一层扣掉当前节点的值；
 * 到叶子时判断 remain 是否正好等于叶子自己的值。
 *
 * 时间 O(n)，空间 O(h)。|| 短路：左边找到就不再搜右边。
 */
public class Solution {

    public boolean hasPathSum(TreeNode root, int targetSum) {
        return f(root, targetSum);
    }

    private boolean f(TreeNode node, int remain) {
        if (node == null) return false;

        // 必须在叶子处判断：题目要求"到叶子"，中途凑到不算
        if (node.left == null && node.right == null) {
            return remain == node.val;
        }

        int next = remain - node.val;   // 当前节点的值用掉了
        return f(node.left, next) || f(node.right, next);
    }

    /** 本地验证用；提交 LeetCode 时删掉。 */
    public static class TreeNode {
        int val;
        TreeNode left;
        TreeNode right;

        TreeNode(int val) {
            this.val = val;
        }
    }
}
