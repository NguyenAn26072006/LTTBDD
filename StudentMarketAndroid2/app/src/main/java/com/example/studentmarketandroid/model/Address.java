package com.example.studentmarketandroid.model;

import com.google.gson.annotations.SerializedName;

public class Address {

    public int id;

    @SerializedName("user_id")
    public int userId;

    @SerializedName("recipient_name")
    public String recipientName;

    public String phone;

    @SerializedName("address_detail")
    public String addressDetail;
}