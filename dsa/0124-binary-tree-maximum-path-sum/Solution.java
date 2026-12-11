/**
 * 124. 二叉树中的最大路径和（困难）
 *
 * 核心：任何路径都有唯一的"拐点"(最高点)。对每个节点当一次拐点，算
 *      l + node.val + r，取全局最大。拐点不一定在根 → 每个节点都要算。
 *
 * 两个公式服务两个不同问题，别混：
 *   node.val + max(l, r) -> 这根子树向上能给父节点多少（路径不能分叉，只能选一侧）
 *   l + node.val + r     -> 经过我这个拐点最长能多长（两侧都走，给全局用）
 */
public class Solution {

    // 不能用 0：全是负数时最大和本身是负数（[-3] → -3），初值 0 会把答案抬成 0
    private int maxSum = Integer.MIN_VALUE;

    public int maxPathSum(TreeNode root) {
        gain(root);            // 必须调用，否则递归没跑、maxSum 永远是初值
        return maxSum;
    }

    /** 以 node 为起点、只向一侧延伸时能拿到的最大和 */
    private int gain(TreeNode node) {
        if (node == null) return 0;

        // 包 max(0, …)：某侧贡献为负就不如不走，路径在当前节点终止。
        // 实测去掉它：8 组用例错 3 组（2(-1)→1、1(-2,3)→3、-1(-2,-3)→-2）
        int l = Math.max(0, gain(node.left));
        int r = Math.max(0, gain(node.right));

        // 以当前节点为拐点：左臂 + 自己 + 右臂（三者都是"和"，不是"节点"）
        maxSum = Math.max(maxSum, l + node.val + r);

        // 向上只能选一条边
        return node.val + Math.max(l, r);
    }
}
