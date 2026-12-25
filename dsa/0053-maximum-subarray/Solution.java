class Solution {
    public int maxSubArray(int[] nums) {
        // current = 以当前元素结尾的最大子数组和；maxSum = 目前全局最大和
        int current = nums[0];
        int maxSum = nums[0];

        for (int i = 1; i < nums.length; i++) {
            current = Math.max(nums[i], current + nums[i]);
            maxSum = Math.max(current, maxSum);
        }
        return maxSum;
    }
}
