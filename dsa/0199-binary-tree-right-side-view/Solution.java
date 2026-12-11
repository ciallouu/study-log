import java.util.*;

/**
 * 199. 二叉树的右视图
 *
 * 层序模板：每层只收"最后一个出队"的节点 —— 它天然就是本层最靠右的那个。
 * 不是"找每层最右边的节点"，而是"取本层出队序列的末位"，这样就不用关心
 * 右边到底有没有孩子（第 3 层只有左子树的节点时，右视图仍然是它）。
 */
public class Solution {
    public List<Integer> rightSideView(TreeNode root) {
        List<Integer> res = new ArrayList<>();
        if (root == null) return res;

        Queue<TreeNode> q = new LinkedList<>();
        q.offer(root);

        while (!q.isEmpty()) {
            // size 必须在 for 外取（与 102 同一个坑）：for 里会 offer 下一层，
            // 用 q.size() 当条件会让"层边界"丢失，实测 1(2(4,5),3(6,7)) 得到 6 个结果
            int size = q.size();
            for (int i = 0; i < size; i++) {
                TreeNode node = q.poll();
                // 本层最后一个（i == size-1）→ 右视图；改成 i == 0 就是左视图
                if (i == size - 1) res.add(node.val);
                if (node.left  != null) q.offer(node.left);
                if (node.right != null) q.offer(node.right);
            }
        }
        return res;
    }
}
