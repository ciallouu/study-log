import java.util.*;

/**
 * 637. 二叉树的层平均值
 *
 * 层序模板第三种问法：每层求和，再除以"本层节点数"。
 * size 在这里有两个身份：①层边界 ②除数 —— 所以它必须来自"本层快照"。
 */
public class Solution {
    public List<Double> averageOfLevels(TreeNode root) {
        List<Double> res = new ArrayList<>();
        if (root == null) return res;          // 题面保证非空，但这行让模板与 199/102 一致

        Queue<TreeNode> q = new LinkedList<>();
        q.offer(root);

        while (!q.isEmpty()) {
            int size = q.size();               // 本层节点数 = 后面的除数
            double sum = 0;                    // 必须是 double：int 相加不会溢出，但 int/int 会截断
            for (int i = 0; i < size; i++) {
                TreeNode node = q.poll();
                sum += node.val;
                if (node.left  != null) q.offer(node.left);
                if (node.right != null) q.offer(node.right);
            }
            // double / int → 二元数值提升(int 先变 double)，结果天然是 double，无需强转
            res.add(sum / size);
        }
        return res;
    }
}
