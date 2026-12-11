/**
 * 98. 验证二叉搜索树
 *
 * 核心等价关系：BST ⟺ 中序遍历序列严格递增。
 *
 * 为什么根不用主动跟右子树比？因为中序访问的是「左子树全部 → 根 → 右子树全部」，
 * 右子树里第一个被访问的节点就是它的最小值；访问到它时 prev 正好是根，
 * 于是 root.val <= prev 这一句就在那一刻完成了"根 < 右子树全体"的判定。
 * 右子树其余节点靠递增关系传递（7 > 6 > 5）。
 */
class Solution {
    // 必须 long：第一个节点前面"什么都没有"，而 Integer.MIN_VALUE 是合法节点值，
    // 用 int 的 MIN_VALUE 当初值会把值恰好是 -2^31 的节点误判成"不大于前驱"
    private long prev = Long.MIN_VALUE;

    public boolean isValidBST(TreeNode root) {
        if (root == null) return true;               // 空树是合法 BST
        if (!isValidBST(root.left)) return false;    // 左：整棵必须合法
        if (root.val <= prev) return false;          // 中：严格递增（<= 顺带判重复值）
        prev = root.val;                             // 记下"上一个被访问的值"
        return isValidBST(root.right);               // 右
    }
}
