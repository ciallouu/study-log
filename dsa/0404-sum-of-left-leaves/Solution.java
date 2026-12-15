/**
 * 404. 左叶子之和
 *
 * dfs(node) 的函数含义：以 node 为根的子树里，所有「左叶子」的值之和；node 为空返回 0。
 * 汇总靠返回值（不是把 int sum 传进去），因为 int 是值传递，改的是副本。
 * 左叶子 = 是父节点的左孩子，且自己没有孩子。
 */
class Solution {

    public int sumOfLeftLeaves(TreeNode root) {
        return dfs(root);
    }

    public int dfs(TreeNode node) {
        int sum = 0;
        if (node == null) {
            return sum;
        }
        // 站在父节点看：我的左孩子是不是「左叶子」
        if (node.left != null && node.left.left == null && node.left.right == null) {
            sum += node.left.val;
        }
        // 左右子树各自交回来的左叶子和
        sum += dfs(node.left);
        sum += dfs(node.right);
        return sum;
    }
}