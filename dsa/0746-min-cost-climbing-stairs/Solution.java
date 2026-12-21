class Solution {
    public int minCostClimbingStairs(int[] cost) {
        int len = cost.length;
        // 第一层和第二层都可以是台阶起点，站在上面不花钱 → dp[0]=dp[1]=0
        int[] dp = new int[len + 1];
        dp[0] = 0;
        dp[1] = 0;
        // 到第 i 阶的最后一步：从 i-1 付 cost[i-1] 跨 1 阶，或从 i-2 付 cost[i-2] 跨 2 阶 → 取 min
        for (int i = 2; i <= len; i++) {
            dp[i] = Math.min(dp[i - 1] + cost[i - 1], dp[i - 2] + cost[i - 2]);
        }
        return dp[len];
    }
}