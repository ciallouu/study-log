import java.util.ArrayList;
import java.util.List;

/**
 * 257. 二叉树的所有路径
 *
 * DFS：把「从根到当前节点」的路径用 String 带着往下走，走到叶子就把这条路径收进结果。
 * 参数约定：path 传进来的是「到当前节点的父节点为止」的路径（不含自己）；箭头属于边，
 * 在「调用孩子」那一刻才加（path + "->"），这样每个孩子拿到的是各自的新串。
 */
class Solution {

    public List<String> binaryTreePaths(TreeNode root) {
        List<String> result = new ArrayList<>();
        dfs(root, "", result);
        return result;
    }

    void dfs(TreeNode node, String path, List<String> result) {
        if (node == null) {
            return;
        }
        // 1) 把自己接上（String 不可变：path + node.val 产生的是新对象，不会影响父/兄弟）
        path = path + node.val;

        // 2) 叶子：一条完整路径到此为止，交上去
        if (node.left == null && node.right == null) {
            result.add(path);
            return;
        }

        // 3) 还没到头：箭头属于「边」，在这里加、各自拿一份
        if (node.left != null) {
            dfs(node.left, path + "->", result);
        }
        if (node.right != null) {
            dfs(node.right, path + "->", result);
        }
    }
}