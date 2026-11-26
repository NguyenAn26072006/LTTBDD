
package com.example.studentmarketandroid.model;

import com.google.gson.annotations.SerializedName;

public class Seller {

    public int id;

    @SerializedName("full_name")
    public String fullName;

    public String phone;

    public String university;

    @SerializedName("avatar_url")
    public String avatarUrl;

    @SerializedName("created_at")
    public String createdAt;
}
