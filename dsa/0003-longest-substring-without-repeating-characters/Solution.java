import java.util.HashMap;
import java.util.Map;

class Solution {
    public int lengthOfLongestSubstring(String s) {
        // 记每个字符最后一次出现的下标
        Map<Character, Integer> lastPos = new HashMap<>();
        int left = 0;
        int maxLen = 0;
        for (int right = 0; right < s.length(); right++) {
            char c = s.charAt(right);
            // 上次出现的位置还在窗口内，才需要把 left 跳过去
            if (lastPos.containsKey(c) && lastPos.get(c) >= left) {
                left = lastPos.get(c) + 1;
            }
            lastPos.put(c, right);
            // 窗口长度不是单调递增的，必须取 max
            maxLen = Math.max(maxLen, right - left + 1);
        }
        return maxLen;
    }
}