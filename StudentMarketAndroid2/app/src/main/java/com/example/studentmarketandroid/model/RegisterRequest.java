
package com.example.studentmarketandroid.model;

public class RegisterRequest {
    public String fullName;
    public String email;
    public String phone;
    public String password;

    public RegisterRequest(String fullName, String email,
                           String phone, String password) {
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.password = password;
    }
}
