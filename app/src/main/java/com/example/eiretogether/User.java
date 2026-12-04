package com.example.eiretogether;

public class User {

    private String email;
    private String role;

    // empty constructor required by firebase
    public User() {
    }

    // create a user profile
    public User(String email, String role) {
        this.email = email;
        this.role = role;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }
}
