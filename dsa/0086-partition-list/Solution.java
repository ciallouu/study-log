package dsa._0086;

/**
 * 86. 分隔链表（中等）
 * 把 < x 的节点放前面、>= x 的放后面，两段内部保持原来的相对顺序。
 *
 * 关键点：
 * 1. 两个 dummy（small / large），各配一个尾指针 —— "要改 next 就需要 dummy"
 * 2. 遍历一次按 val < x 分流，尾指针跟着移动
 * 3. 拼两段（smallTail.next = dummyLarge.next）+ 剪旧尾（largeTail.next = null）
 *    —— 第二行不写就成环
 */
public class Solution {

    public ListNode partition(ListNode head, int x) {
        ListNode dummySmall = new ListNode(0);
        ListNode dummyLarge = new ListNode(0);
        ListNode smallTail = dummySmall;   // 小链尾指针，初始指向虚拟头
        ListNode largeTail = dummyLarge;   // 大链尾指针

        ListNode curr = head;
        while (curr != null) {
            if (curr.val < x) {
                smallTail.next = curr;
                smallTail = curr;
            } else {
                largeTail.next = curr;
                largeTail = curr;
            }
            curr = curr.next;
        }

        // 拼两段
        smallTail.next = dummyLarge.next;
        // 剪旧尾：不写就成环
        largeTail.next = null;

        return dummySmall.next;
    }

    // LeetCode 已提供 ListNode 定义；本地测试时取消下面注释
    // static class ListNode {
    //     int val;
    //     ListNode next;
    //     ListNode(int val) { this.val = val; }
    // }
}
