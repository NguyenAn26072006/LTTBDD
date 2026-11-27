
package com.example.studentmarketandroid.model;

public class UpdateProfileRequest {

    public String fullName;
    public String phone;
    public String university;

    public UpdateProfileRequest(
            String fullName,
            String phone,
            String university) {

        this.fullName = fullName;
        this.phone = phone;
        this.university = university;
    }
}
