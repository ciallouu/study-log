class Solution {
    public int rob(int[] nums) {
        int n = nums.length;
        // dp[i] = 前 i 间房能偷到的最大金额
        int[] dp = new int[n + 1];
        dp[0] = 0;          // 0 间房
        dp[1] = nums[0];    // 前 1 间
        for (int i = 2; i <= n; i++) {
            // 不偷第 i 间 → dp[i-1]；偷第 i 间 → dp[i-2] + nums[i-1]（第 i-1 间不能偷）
            dp[i] = Math.max(dp[i - 1], dp[i - 2] + nums[i - 1]);
        }
        return dp[n];
    }
}