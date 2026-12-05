
package com.example.studentmarketadmin.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentmarketadmin.R;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminOrderAdapter
        extends RecyclerView.Adapter<AdminOrderAdapter.OrderViewHolder> {

    private final List<Map<String, Object>> orderList;

    public AdminOrderAdapter(List<Map<String, Object>> orderList) {
        this.orderList = orderList;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_order, parent, false);

        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull OrderViewHolder holder, int position) {

        Map<String, Object> order = orderList.get(position);

        String orderId = getText(order, "order_id");
        String buyerName = getText(order, "buyer_name");
        String createdAt = getText(order, "created_at");
        String productName = getText(order, "product_name");
        String status = getText(order, "order_status");

        double total = getNumber(order, "total_amount");

        holder.tvOrderCode.setText("Đơn hàng #" + orderId);
        holder.tvOrderBuyer.setText("Khách hàng: " + buyerName);
        holder.tvOrderDate.setText("Ngày đặt: " + createdAt);
        holder.tvOrderProduct.setText("Sản phẩm: " + productName);

        NumberFormat formatter =
                NumberFormat.getInstance(new Locale("vi", "VN"));

        holder.tvOrderTotal.setText(
                formatter.format(total) + " đ"
        );

        holder.tvOrderStatus.setText(getStatusLabel(status));
        holder.tvOrderStatus.setTextColor(
                holder.itemView.getContext().getColor(
                        getStatusColor(status)
                )
        );

        holder.btnViewOrderDetail.setOnClickListener(v -> {
            // Chức năng xem chi tiết sẽ làm ở màn hình tiếp theo.
        });
    }

    private String getText(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private double getNumber(Map<String, Object> data, String key) {
        Object value = data.get(key);

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception e) {
            return 0;
        }
    }

    private String getStatusLabel(String status) {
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
                return "Hoàn thành";
            case "CANCELLED":
                return "Đã hủy";
            default:
                return status;
        }
    }

    private int getStatusColor(String status) {
        switch (status) {
            case "COMPLETED":
                return R.color.admin_green;
            case "CANCELLED":
                return R.color.admin_red;
            case "SHIPPING":
            case "READY_FOR_PICKUP":
                return R.color.admin_orange;
            default:
                return R.color.admin_blue;
        }
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {

        TextView tvOrderCode;
        TextView tvOrderStatus;
        TextView tvOrderBuyer;
        TextView tvOrderDate;
        TextView tvOrderProduct;
        TextView tvOrderTotal;
        Button btnViewOrderDetail;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);

            tvOrderCode = itemView.findViewById(R.id.tvOrderCode);
            tvOrderStatus = itemView.findViewById(R.id.tvOrderStatus);
            tvOrderBuyer = itemView.findViewById(R.id.tvOrderBuyer);
            tvOrderDate = itemView.findViewById(R.id.tvOrderDate);
            tvOrderProduct = itemView.findViewById(R.id.tvOrderProduct);
            tvOrderTotal = itemView.findViewById(R.id.tvOrderTotal);
            btnViewOrderDetail =
                    itemView.findViewById(R.id.btnViewOrderDetail);
        }
    }
}
