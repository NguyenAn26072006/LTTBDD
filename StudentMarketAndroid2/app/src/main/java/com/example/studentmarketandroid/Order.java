
package com.example.studentmarketandroid;

import com.google.gson.annotations.SerializedName;

public class Order {

    @SerializedName("order_id")
    public int orderId;

    @SerializedName("buyer_id")
    public int buyerId;

    @SerializedName("seller_id")
    public int sellerId;

    @SerializedName("delivery_method")
    public String deliveryMethod;

    @SerializedName("total_amount")
    public double totalAmount;

    @SerializedName("order_status")
    public String orderStatus;

    @SerializedName("product_id")
    public int productId;

    @SerializedName("product_name")
    public String productName;

    @SerializedName("unit_price")
    public double unitPrice;

    public int quantity;

    @SerializedName("payment_method")
    public String paymentMethod;

    @SerializedName("payment_status")
    public String paymentStatus;

    @SerializedName("created_at")
    public String createdAt;

    @SerializedName(value = "image_url", alternate = {
            "product_image",
            "imageUrl",
            "productImage",
            "image",
            "product_imageUrl",
            "img"
    })
    public String imageUrl;
}
