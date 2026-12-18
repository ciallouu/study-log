/**
 * 515. 在每个树行中找最大值
 * https://leetcode.cn/problems/find-largest-value-in-each-tree-row/
 *
 * 102 层序遍历模板 + 每层取 max：
 *   max 在"层内"更新（循环里），res.add(max) 在"层末"执行（for 外面）。
 */
public class Solution {

    public List<Integer> largestValues(TreeNode root) {
        List<Integer> res = new ArrayList<>();
        if (root == null) return res;

        Queue<TreeNode> queue = new LinkedList<>();
        queue.offer(root);

        while (!queue.isEmpty()) {
            int size = queue.size();              // 先固定本层节点数
            int max = Integer.MIN_VALUE;          // 本层最大值，初值必须是最小值
            for (int i = 0; i < size; i++) {
                TreeNode node = queue.poll();
                max = Math.max(max, node.val);    // ① 层内更新
                if (node.left  != null) queue.offer(node.left);
                if (node.right != null) queue.offer(node.right);
            }
            res.add(max);                         // ② 层末才加
        }
        return res;
    }
}