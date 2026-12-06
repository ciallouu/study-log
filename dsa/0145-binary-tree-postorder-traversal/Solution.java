import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * 145. 二叉树的后序遍历（左 -> 右 -> 根）
 *
 * 两版：
 *  1) postorderTraversal          递归：左右根，直接写，不需要反转
 *  2) postorderTraversalIterative 迭代：走「根右左」再整体反转（前序的镜像技巧）
 *
 * 为什么迭代走「根右左」再反转等于「左右根」：
 *   设「根右左」的输出为 A B C ...
 *   反转后阅读顺序倒过来，等价于原树的「左右根」顺序。
 *   严格说：根在首位 -> 反转后在末位；右在左前 -> 反转后在左后。
 */
class Solution {

    // ===== 1. 递归版（最自然）=====
    public List<Integer> postorderTraversal(TreeNode root) {
        List<Integer> res = new ArrayList<>();
        dfs(root, res);
        return res;
    }

    private void dfs(TreeNode node, List<Integer> res) {
        if (node == null) {
            return;
        }
        dfs(node.left, res);      // ① 左
        dfs(node.right, res);     // ② 右
        res.add(node.val);        // ③ 根放最后
    }

    // ===== 2. 迭代版（前序镜像 + 反转）=====
    public List<Integer> postorderTraversalIterative(TreeNode root) {
        List<Integer> res = new ArrayList<>();
        if (root == null) {
            return res;
        }

        Deque<TreeNode> stack = new ArrayDeque<>();
        stack.push(root);

        while (!stack.isEmpty()) {
            TreeNode node = stack.pop();
            res.add(node.val);

            // 要得到「根右左」：先压左、再压右（后进的右先弹出）
            if (node.left != null) {
                stack.push(node.left);
            }
            if (node.right != null) {
                stack.push(node.right);
            }
        }

        Collections.reverse(res);     // 根右左 -> 反转 -> 左右根
        return res;
    }
}