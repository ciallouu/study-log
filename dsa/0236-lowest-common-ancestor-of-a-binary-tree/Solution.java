class Solution {
    public TreeNode lowestCommonAncestor(TreeNode root, TreeNode p, TreeNode q) {
        // ① 终止条件：空树 → 没找到；root 就是 p 或 q → 自己就是"最近的那个"（另一侧无论在哪，都得经过 root）
        if (root == null || root == p || root == q) return root;

        // ② 分别去左右子树找，返回的可能是 p、q、它们的祖先，或 null（表示这棵子树里一个都没有）
        TreeNode left  = lowestCommonAncestor(root.left,  p, q);
        TreeNode right = lowestCommonAncestor(root.right, p, q);

        // ③ 两边都找到了 → p、q 分居 root 两侧 → root 就是最近公共祖先
        if (left != null && right != null) return root;

        // ④ 只一边找到 → 那个返回值就是答案（另一边在这棵子树里一个都没有，不用管）
        //    两边都没找到时返回 null，向上层表示"这里什么都没有"
        return right != null ? right : left;
    }
}
