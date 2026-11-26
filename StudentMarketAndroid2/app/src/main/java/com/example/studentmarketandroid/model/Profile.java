
package com.example.studentmarketandroid.model;

import com.google.gson.annotations.SerializedName;

public class Profile {

    public int id;

    @SerializedName("full_name")
    public String fullName;

    public String email;
    public String phone;
    public String university;

    @SerializedName("avatar_url")
    public String avatarUrl;

    @SerializedName("address_id")
    public Integer addressId;

    @SerializedName("recipient_name")
    public String recipientName;

    @SerializedName("address_phone")
    public String addressPhone;

    @SerializedName("address_detail")
    public String addressDetail;
}
