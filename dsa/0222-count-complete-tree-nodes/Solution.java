/**
 * 222. 完全二叉树的节点个数
 * https://leetcode.cn/problems/count-complete-tree-nodes/
 *
 * 判据：完全二叉树里左右子树高度差只能是 0 或 1。
 *   leftH == rightH      → 左子树一定是满二叉树，节点数 2^leftH - 1
 *   leftH == rightH + 1  → 右子树一定是满二叉树，节点数 2^rightH - 1
 * 满的那棵直接用公式算，不递归；只递归另一棵 —— 这是从 O(n) 降到 O(log²n) 的关键。
 */
public class Solution {

    public int countNodes(TreeNode root) {
        if (root == null) return 0;

        int leftH = height(root.left);
        int rightH = height(root.right);

        if (leftH == rightH) {
            // 左子树是满的：2^leftH - 1 个 + 根 1 个 + 右子树递归
            return (1 << leftH) - 1 + 1 + countNodes(root.right);
        } else {
            // 右子树是满的
            return (1 << rightH) - 1 + 1 + countNodes(root.left);
        }
    }

    // 沿最左路径数层数（完全二叉树里最左路径 = 树高），O(log n)
    private int height(TreeNode node) {
        int h = 0;
        while (node != null) {
            h++;
            node = node.left;
        }
        return h;
    }
}