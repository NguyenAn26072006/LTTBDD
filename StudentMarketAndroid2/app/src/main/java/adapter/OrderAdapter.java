
package adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentmarketandroid.Order;
import com.example.studentmarketandroid.OrderDetailActivity;
import com.example.studentmarketandroid.R;
import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Product;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.OrderViewHolder> {

    private List<Order> orders;

    public OrderAdapter(List<Order> orders) {
        this.orders = orders;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order, parent, false);

        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull OrderViewHolder holder, int position) {

        Order order = orders.get(position);

        android.util.Log.d("OrderAdapter", "Order ID: " + order.orderId + ", Product ID: " + order.productId + ", Name: " + order.productName + ", imageUrl: " + order.imageUrl);

        holder.tvOrderProductName.setText(order.productName);

        if (order.imageUrl != null && !order.imageUrl.trim().isEmpty()) {
            String fullImageUrl = buildImageUrl(order.imageUrl);
            com.bumptech.glide.Glide.with(holder.itemView.getContext())
                    .load(fullImageUrl)
                    .placeholder(R.drawable.sm_image_placeholder)
                    .error(R.drawable.sm_image_placeholder)
                    .centerCrop()
                    .into(holder.ivOrderProduct);
        } else {
            holder.ivOrderProduct.setImageResource(R.drawable.sm_image_placeholder);
            if (order.productId > 0) {
                RetrofitClient.getApiService().getProductById(order.productId).enqueue(new Callback<Product>() {
                    @Override
                    public void onResponse(Call<Product> call, Response<Product> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().imageUrl != null) {
                            order.imageUrl = response.body().imageUrl;
                            int currentPos = holder.getBindingAdapterPosition();
                            if (currentPos != RecyclerView.NO_POSITION) {
                                notifyItemChanged(currentPos);
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<Product> call, Throwable t) {
                    }
                });
            }
        }

        holder.tvOrderQuantity.setText(
                order.quantity + " sản phẩm");

        NumberFormat formatter = NumberFormat.getInstance(
                new Locale("vi", "VN"));

        holder.tvOrderPrice.setText(
                formatter.format(order.totalAmount) + "đ");

        holder.tvOrderStatus.setText(
                getStatusName(order.orderStatus));

        // Xem chi tiết đơn hàng
        holder.btnOrderDetail.setOnClickListener(v -> {

            Intent intent = new Intent(
                    v.getContext(),
                    OrderDetailActivity.class);

            intent.putExtra("orderId", order.orderId);
            intent.putExtra("productName", order.productName);
            intent.putExtra("status", order.orderStatus);
            intent.putExtra("totalAmount", order.totalAmount);
            intent.putExtra("unitPrice", order.unitPrice);
            intent.putExtra("paymentMethod", order.paymentMethod);

            v.getContext().startActivity(intent);
        });

        // Chỉ hiện nút khi đơn đang giao hoặc chờ nhận
        boolean canConfirm =
                "SHIPPING".equals(order.orderStatus)
                        || "READY_FOR_PICKUP".equals(order.orderStatus);

        holder.btnConfirmReceived.setVisibility(
                canConfirm ? View.VISIBLE : View.GONE);

        holder.btnConfirmReceived.setEnabled(true);

        // Người mua xác nhận đã nhận hàng
        holder.btnConfirmReceived.setOnClickListener(v -> {

            Context context = v.getContext();

            int buyerId = context.getSharedPreferences(
                    "StudentMarket",
                    Context.MODE_PRIVATE
            ).getInt("userId", -1);

            if (buyerId <= 0) {
                Toast.makeText(
                        context,
                        "Không tìm thấy tài khoản người mua",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            new androidx.appcompat.app.AlertDialog.Builder(context)
                    .setTitle("Xác nhận nhận hàng")
                    .setMessage("Bạn đã nhận được sản phẩm này?")
                    .setNegativeButton("Chưa", (dialog, which) -> dialog.dismiss())
                    .setPositiveButton("Đã nhận", (dialog, which) -> {

                        holder.btnConfirmReceived.setEnabled(false);

                        Map<String, Object> request = new HashMap<>();
                        request.put("buyerId", buyerId);

                        ApiService apiService =
                                RetrofitClient.getApiService();

                        apiService.confirmOrderReceived(
                                order.orderId,
                                request
                        ).enqueue(new Callback<Map<String, Object>>() {

                            @Override
                            public void onResponse(
                                    Call<Map<String, Object>> call,
                                    Response<Map<String, Object>> response) {

                                if (response.isSuccessful()
                                        && response.body() != null
                                        && Boolean.TRUE.equals(
                                        response.body().get("success"))) {

                                    order.orderStatus = "COMPLETED";

                                    int currentPosition =
                                            holder.getBindingAdapterPosition();

                                    if (currentPosition != RecyclerView.NO_POSITION) {
                                        notifyItemChanged(currentPosition);
                                    }

                                    Toast.makeText(
                                            context,
                                            "Xác nhận nhận hàng thành công!",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                } else {
                                    holder.btnConfirmReceived.setEnabled(true);

                                    Toast.makeText(
                                            context,
                                            "Không thể xác nhận nhận hàng",
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            }

                            @Override
                            public void onFailure(
                                    Call<Map<String, Object>> call,
                                    Throwable t) {

                                holder.btnConfirmReceived.setEnabled(true);

                                Toast.makeText(
                                        context,
                                        "Lỗi kết nối: " + t.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        });
                    })
                    .show();
        });
    }

    private String getStatusName(String status) {

        if (status == null) return "Không xác định";

        switch (status) {
            case "PENDING":
                return "Chờ xác nhận";
            case "CONFIRMED":
                return "Đã xác nhận";
            case "PREPARING":
                return "Đang chuẩn bị";
            case "SHIPPING":
                return "Đang giao";
            case "READY_FOR_PICKUP":
                return "Chờ nhận hàng";
            case "COMPLETED":
                return "Đã giao";
            case "CANCELLED":
                return "Đã hủy";
            default:
                return status;
        }
    }

    @Override
    public int getItemCount() {
        return orders == null ? 0 : orders.size();
    }

    private String buildImageUrl(String originalUrl) {
        if (originalUrl == null || originalUrl.trim().isEmpty()) {
            return null;
        }
        String trimmedUrl = originalUrl.trim();
        String baseUrl = RetrofitClient.getBaseUrl();
        if (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://")) {
            android.net.Uri imageUri = android.net.Uri.parse(trimmedUrl);
            String host = imageUri.getHost();
            if ("localhost".equalsIgnoreCase(host)
                    || "127.0.0.1".equalsIgnoreCase(host)
                    || "10.0.2.2".equalsIgnoreCase(host)
                    || (host != null && host.endsWith(".trycloudflare.com"))) {
                String path = imageUri.getEncodedPath();
                String resolvedPath = path == null ? "" : (path.startsWith("/") ? path.substring(1) : path);
                String resultUrl = baseUrl + resolvedPath;
                if (imageUri.getEncodedQuery() != null) {
                    resultUrl += "?" + imageUri.getEncodedQuery();
                }
                return resultUrl;
            }
            return trimmedUrl;
        }
        String cleanPath = trimmedUrl.startsWith("/") ? trimmedUrl.substring(1) : trimmedUrl;
        return baseUrl + cleanPath;
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {

        ImageView ivOrderProduct;
        TextView tvOrderProductName;
        TextView tvOrderQuantity;
        TextView tvOrderPrice;
        TextView tvOrderStatus;
        TextView btnOrderDetail;
        TextView btnConfirmReceived;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);

            ivOrderProduct = itemView.findViewById(R.id.ivOrderProduct);
            tvOrderProductName = itemView.findViewById(R.id.tvOrderProductName);
            tvOrderQuantity = itemView.findViewById(R.id.tvOrderQuantity);
            tvOrderPrice = itemView.findViewById(R.id.tvOrderPrice);
            tvOrderStatus = itemView.findViewById(R.id.tvOrderStatus);
            btnOrderDetail = itemView.findViewById(R.id.btnOrderDetail);
            btnConfirmReceived = itemView.findViewById(R.id.btnConfirmReceived);
        }
    }
}
