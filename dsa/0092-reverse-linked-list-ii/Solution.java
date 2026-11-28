package dsa._0092;

/**
 * 92. 反转链表 II（中等）
 * 反转第 left 到第 right 个节点（1-indexed），其余原样。
 *
 * 关键点：
 * 1. dummy 解决 left == 1（没有"前一个节点"可挂）
 * 2. pre 走 left-1 步，停在反转段的前驱
 * 3. 逐个头插（等价于 206 的原地反转），走 right-left+1 次
 * 4. 两处接回：pre.next.next = 后半段，pre.next = 新头。顺序不能换！
 */
public class Solution {

    public ListNode reverseBetween(ListNode head, int left, int right) {
        ListNode dummy = new ListNode(0);
        dummy.next = head;

        // pre 停在反转段的前一个节点
        ListNode pre = dummy;
        for (int i = 0; i < left - 1; i++) {
            pre = pre.next;
        }

        // 反转 (right - left + 1) 个节点
        ListNode cur = pre.next;
        ListNode pre1 = null;
        for (int i = left; i <= right; i++) {
            ListNode temp = cur;
            cur = cur.next;
            temp.next = pre1;
            pre1 = temp;
        }

        // 先接尾巴（此时 pre.next 仍是反转前的第一个节点 = 反转后的尾巴）
        pre.next.next = cur;
        // 再挂新头
        pre.next = pre1;

        return dummy.next;
    }

    // LeetCode 已提供 ListNode 定义；本地测试时取消下面注释
    // static class ListNode {
    //     int val;
    //     ListNode next;
    //     ListNode(int val) { this.val = val; }
    // }
}
