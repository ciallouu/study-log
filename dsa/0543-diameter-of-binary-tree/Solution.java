/**
 * 543. 二叉树的直径
 * 直径 = 任意两节点间最长路径的「边数」，不一定要经过根。
 *
 * 核心：任何一条路径都有一个最高拐点 x；经过 x 的最长路径 = depth(x.left) + depth(x.right)。
 *      所以「在每个节点上算一次 l + r，取全局最大值」；depth 的返回值继续服务上层。
 */
class Solution {

    /** 外挂变量：遍历过程中顺带收集的全局最大值（depth 的返回值已被高度占用） */
    private int longest = 0;

    public int diameterOfBinaryTree(TreeNode root) {
        depth(root);          // 必须真的走一遍，longest 才会被填
        return longest;
    }

    /** 返回以 node 为根的子树「节点数高度」（叶子 = 1，null = 0） */
    private int depth(TreeNode node) {
        if (node == null) return 0;
        int l = depth(node.left);
        int r = depth(node.right);
        // 拐点是 node 时的路径边数：l 与 r 都不含 node 自己，路径节点数 = l+r+1，边数 = 节点数-1 = l+r
        longest = Math.max(longest, l + r);
        // 返回给父节点用的是「一条腿的高度」，所以取 max 而不是相加
        return Math.max(l, r) + 1;
    }
}