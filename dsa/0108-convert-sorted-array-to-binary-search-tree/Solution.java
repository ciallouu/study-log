package dsa.sorted_array_to_bst;

/**
 * 108. 将有序数组转换为二叉搜索树（Easy）
 *
 * 分治：每次取有序数组中位数建根，左半段建左子树、右半段建右子树。
 * "取中位数"这一个动作同时满足两件事：
 *   ① BST 性质——左边全小、右边全大；
 *   ② 高度平衡——左右元素个数最多差 1，子树高度最多差 1。
 *
 * 时间 O(n)：每个元素建一个节点，且只建一次。
 * 空间 O(log n)：递归栈深度 = 树高。
 */
public class Solution {

    public TreeNode sortedArrayToBST(int[] nums) {
        return build(nums, 0, nums.length - 1);
    }

    /**
     * 闭区间 [left, right]。
     * left == right 表示还剩 1 个元素，必须建节点；只有 left > right 才是空。
     */
    private TreeNode build(int[] nums, int left, int right) {
        if (left > right) return null;

        // 本数组规模 n <= 10^4，left + right 最多 2 万，不会溢出 int。
        // 若下标可能接近 Integer.MAX_VALUE，应写 left + (right - left) / 2。
        int mid = (left + right) / 2;

        TreeNode node = new TreeNode(nums[mid]);
        node.left = build(nums, left, mid - 1);    // mid 已被占用，左段到 mid-1
        node.right = build(nums, mid + 1, right);  // 右段从 mid+1 开始
        return node;
    }

    /** 本地验证用；提交 LeetCode 时删掉。 */
    public static class TreeNode {
        int val;
        TreeNode left;
        TreeNode right;

        TreeNode(int val) {
            this.val = val;
        }
    }
}
