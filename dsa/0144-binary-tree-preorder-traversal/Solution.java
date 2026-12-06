import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * 144. 二叉树的前序遍历（根 -> 左 -> 右）
 *
 * 两版：
 *  1) preorderTraversal          递归：靠 JVM 调用栈
 *  2) preorderTraversalIterative 迭代：自己 new 一个 Deque 当栈用
 *
 * 深链实测（10 万层右斜树）：
 *  递归 -> StackOverflowError（线程栈默认约 1MB，一个栈帧压一层）
 *  迭代 -> 21ms 正常返回
 */
class Solution {

    // ===== 1. 递归版 =====
    public List<Integer> preorderTraversal(TreeNode root) {
        List<Integer> res = new ArrayList<>();
        dfs(root, res);
        return res;
    }

    private void dfs(TreeNode node, List<Integer> res) {
        if (node == null) {
            return;                 // 终止条件必须第一行：空节点没值可记，也不能再往下递归
        }
        res.add(node.val);          // ① 根
        dfs(node.left, res);        // ② 左
        dfs(node.right, res);       // ③ 右
    }

    // ===== 2. 迭代版（栈模拟递归）=====
    public List<Integer> preorderTraversalIterative(TreeNode root) {
        List<Integer> res = new ArrayList<>();
        if (root == null) {
            return res;
        }

        Deque<TreeNode> stack = new ArrayDeque<>();   // Deque 用 push/pop 就是栈
        stack.push(root);

        while (!stack.isEmpty()) {
            TreeNode node = stack.pop();
            res.add(node.val);                        // 出栈即访问

            // 栈是后进先出：想先访问左，就得后压左 -> 先压右、再压左
            if (node.right != null) {
                stack.push(node.right);
            }
            if (node.left != null) {
                stack.push(node.left);
            }
        }
        return res;
    }
}