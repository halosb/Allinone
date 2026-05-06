package com.cdcas.allinone.model;

public class User {
    private int id;
    private String username;
    private String password;
    private boolean isFirstLogin;

    public User() {}

    public User(String username, String password, boolean isFirstLogin) {
        this.username = username;
        this.password = password;
        this.isFirstLogin = isFirstLogin;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public boolean isFirstLogin() { return isFirstLogin; }
    public void setFirstLogin(boolean firstLogin) { isFirstLogin = firstLogin; }
}
