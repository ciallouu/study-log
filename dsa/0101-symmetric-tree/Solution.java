package dsa.symmetric_tree;

/**
 * 101. 对称二叉树（Easy）
 *
 * 判据：整棵树关于中轴线镜像，等价于"左子树与右子树互为镜像"。
 *
 * 注意：不是"左右子树各自对称"——那是另一件事（反例见 notes.md）。
 *
 * 本质是双指针同步前序遍历：先比 a、b 自己，再交叉下探（a 左 ↔ b 右）。
 * 时间复杂度 O(n)，空间 O(h)（递归栈深度）。
 */
public class Solution {

    public boolean isSymmetric(TreeNode root) {
        if (root == null) return true;
        return mirror(root.left, root.right);
    }

    /**
     * 判断 a、b 两棵子树是否互为镜像。
     * 注意两行判空的顺序不可交换：先"都空"后"有一个空"，
     * 否则"都空"会掉进第二个分支被判成不对称。
     */
    private boolean mirror(TreeNode a, TreeNode b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        if (a.val != b.val) return false;

        // 交叉：a 的左 ↔ b 的右，a 的右 ↔ b 的左
        return mirror(a.left, b.right) && mirror(a.right, b.left);
    }

    /** 本地验证用的节点定义；提交 LeetCode 时删掉本类。 */
    public static class TreeNode {
        int val;
        TreeNode left;
        TreeNode right;

        TreeNode(int val) {
            this.val = val;
        }
    }
}
