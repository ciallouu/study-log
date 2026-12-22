import java.util.Arrays;

class Solution {
    public int coinChange(int[] coins, int amount) {
        // dp[i] = 凑出金额 i 所需的最少硬币数
        int[] dp = new int[amount + 1];
        // amount+1 当作"无穷大"：合法答案最多 amount 枚（全用 1 元），所以它一定比任何合法答案大
        // 顺序不能反：fill 会把 dp[0] 也覆盖掉，必须先 fill 再设 dp[0] = 0
        Arrays.fill(dp, amount + 1);
        dp[0] = 0;
        for (int i = 1; i <= amount; i++) {
            for (int coin : coins) {
                if (coin <= i) {
                    // 最后一枚硬币是 coin → 之前凑出 i-coin，所需最少硬币数是 dp[i-coin]
                    dp[i] = Math.min(dp[i], dp[i - coin] + 1);
                }
            }
        }
        return dp[amount] > amount ? -1 : dp[amount];
    }
}
