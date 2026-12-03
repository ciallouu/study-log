class Solution {
    public boolean isAnagram(String s, String t) {
        if (s.length() != t.length()) return false;

        int[] cnt = new int[26];
        for (int i = 0; i < s.length(); i++) {
            cnt[s.charAt(i) - 'a'] += 1;
        }
        for (int i = 0; i < t.length(); i++) {
            cnt[t.charAt(i) - 'a'] -= 1;
        }
        for (int c : cnt) {
            if (c != 0) return false;
        }
        return true;
    }
}
