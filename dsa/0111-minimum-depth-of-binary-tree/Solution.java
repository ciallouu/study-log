/**
 * 111. 二叉树的最小深度
 * https://leetcode.cn/problems/minimum-depth-of-binary-tree/
 *
 * 判据：最小深度 = 从根到最近叶子节点的节点数。
 * 坑：只有一条边时，不能拿 null 那一侧的 0 去参与 min，否则"不存在"会被当成"最短"。
 */
public class Solution {

    public int minDepth(TreeNode root) {
        if (root == null) return 0;                              // 基例：空树深度 0

        // 单边为空：只能走那条唯一存在的边（这一侧的 0 是"没有路"，不是"最短"）
        if (root.left == null) return minDepth(root.right) + 1;
        if (root.right == null) return minDepth(root.left) + 1;

        // 两边都存在，min 才有意义
        return Math.min(minDepth(root.left), minDepth(root.right)) + 1;
    }

    static class TreeNode {
        int val; TreeNode left, right;
        TreeNode(int v) { val = v; }
    }
}
