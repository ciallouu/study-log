import java.util.ArrayList;
import java.util.List;

/**
 * 114. 二叉树展开为链表
 * 思路：前序遍历收集节点 → 按收集顺序原地串成只有右孩子的链
 * 时间 O(n)，空间 O(n)（收集用的 List）
 */
class Solution {
    private List<TreeNode> order = new ArrayList<>();

    public void flatten(TreeNode root) {
        dfsCollect(root);
        int n = order.size();
        for (int i = 0; i < n; i++) {
            TreeNode cur = order.get(i);
            cur.left = null;
            cur.right = (i == n - 1) ? null : order.get(i + 1);
        }
    }

    private void dfsCollect(TreeNode node) {
        if (node == null) return;
        order.add(node);
        dfsCollect(node.left);
        dfsCollect(node.right);
    }
}