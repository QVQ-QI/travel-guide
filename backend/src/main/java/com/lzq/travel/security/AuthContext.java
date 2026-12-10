package com.lzq.travel.security;

public class AuthContext {
    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USERNAME = new ThreadLocal<>();
    private static final ThreadLocal<String> ROLE = new ThreadLocal<>();

    public static void set(Long id, String username, String role) {
        USER_ID.set(id); USERNAME.set(username); ROLE.set(role);
    }
    public static Long getUserId() { return USER_ID.get(); }
    public static String getUsername() { return USERNAME.get(); }
    public static String getRole() { return ROLE.get(); }
    public static boolean isAdmin() { return "ADMIN".equals(ROLE.get()); }
    public static void clear() { USER_ID.remove(); USERNAME.remove(); ROLE.remove(); }
}
