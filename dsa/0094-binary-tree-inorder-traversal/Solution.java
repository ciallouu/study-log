import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * 94. 二叉树的中序遍历（左 -> 根 -> 右）
 *
 * 两版：
 *  1) inorderTraversal          递归：只改三行顺序
 *  2) inorderTraversalIterative 迭代：不能照抄前序，要「先一路向左到底」
 *
 * 关键差异（和前序比）：
 *  前序 = 弹出即访问，再压右压左；
 *  中序 = 弹出时它的左子树必须已经处理完，所以要先 while 一路向左压栈。
 */
class Solution {

    // ===== 1. 递归版 =====
    public List<Integer> inorderTraversal(TreeNode root) {
        List<Integer> res = new ArrayList<>();
        dfs(root, res);
        return res;
    }

    private void dfs(TreeNode node, List<Integer> res) {
        if (node == null) {
            return;
        }
        dfs(node.left, res);        // ① 左
        res.add(node.val);          // ② 根
        dfs(node.right, res);       // ③ 右
    }

    // ===== 2. 迭代版 =====
    public List<Integer> inorderTraversalIterative(TreeNode root) {
        List<Integer> res = new ArrayList<>();
        Deque<TreeNode> stack = new ArrayDeque<>();
        TreeNode cur = root;

        // 两个条件缺一不可：
        //   cur != null        -> 还有子树要走（初始时 stack 为空，靠它进循环）
        //   !stack.isEmpty()   -> 还有祖先没被访问
        while (cur != null || !stack.isEmpty()) {
            while (cur != null) {       // 一路向左，把路径压栈
                stack.push(cur);
                cur = cur.left;
            }
            cur = stack.pop();          // 此时左子树已处理完，可以访问根
            res.add(cur.val);
            cur = cur.right;            // 转向右子树，下一轮继续向左
        }
        return res;
    }
}