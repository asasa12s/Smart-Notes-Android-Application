package com.Notes;

public class UserSession {
    private static UserSession instance;
    private byte[] profileImage;
    private String userName;

    private UserSession() {}

    public static UserSession getInstance() {
        if (instance == null) instance = new UserSession();
        return instance;
    }

    public byte[] getProfileImage() { return profileImage; }
    public void setProfileImage(byte[] img) { this.profileImage = img; }
    public String getUserName() { return userName; }
    public void setUserName(String name) { this.userName = name; }
}