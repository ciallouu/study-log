/**
 * 105. 从前序与中序遍历序列构造二叉树
 *
 * 核心：前序的第一个元素永远是当前子树的根；在中序里找到这个根的下标 k，
 *       k 左边是左子树、右边是右子树，左子树大小 = k - inL。
 *
 * 用 HashMap 把「中序的值 → 下标」提前存好，每层 O(1) 取 k，整体 O(n)。
 * 参数全部是闭区间：preL/preR 是当前子树在前序里的范围，inL/inR 是在中序里的范围。
 */
class Solution {

    private int[] preorder;
    private int[] inorder;
    private Map<Integer, Integer> index;   // 值 -> 它在中序里的下标

    public TreeNode buildTree(int[] preorder, int[] inorder) {
        this.preorder = preorder;
        this.inorder = inorder;
        index = new HashMap<>();
        for (int i = 0; i < inorder.length; i++) {
            index.put(inorder[i], i);
        }
        return build(0, preorder.length - 1, 0, inorder.length - 1);
    }

    TreeNode build(int preL, int preR, int inL, int inR) {
        if (preL > preR) return null;                    // 区间为空 = 没有节点
        TreeNode root = new TreeNode(preorder[preL]);    // 前序第一个就是根
        int k = index.get(preorder[preL]);               // 根在中序里的下标
        int leftSize = k - inL;                          // 左子树有几个节点
        root.left  = build(preL + 1, preL + leftSize, inL, k - 1);
        root.right = build(preL + leftSize + 1, preR, k + 1, inR);
        return root;
    }
}
