
package adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;


import com.example.studentmarketandroid.Order;
import com.example.studentmarketandroid.R;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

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

        holder.tvOrderProductName.setText(order.productName);

        holder.tvOrderQuantity.setText(
                order.quantity + " sản phẩm");

        NumberFormat formatter = NumberFormat.getInstance(
                new Locale("vi", "VN"));

        holder.tvOrderPrice.setText(
                formatter.format(order.totalAmount) + "đ");

        holder.tvOrderStatus.setText(
                getStatusName(order.orderStatus));
        holder.btnOrderDetail.setOnClickListener(v -> {
            android.content.Intent intent =
                    new android.content.Intent(
                            v.getContext(),
                            com.example.studentmarketandroid.OrderDetailActivity.class);

            intent.putExtra("orderId", order.orderId);
            intent.putExtra("productName", order.productName);
            intent.putExtra("status", order.orderStatus);
            intent.putExtra("totalAmount", order.totalAmount);
            intent.putExtra("unitPrice", order.unitPrice);
            intent.putExtra("paymentMethod", order.paymentMethod);

            v.getContext().startActivity(intent);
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

    static class OrderViewHolder extends RecyclerView.ViewHolder {

        ImageView ivOrderProduct;
        TextView tvOrderProductName;
        TextView tvOrderQuantity;
        TextView tvOrderPrice;
        TextView tvOrderStatus;
        TextView btnOrderDetail;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);

            ivOrderProduct = itemView.findViewById(R.id.ivOrderProduct);
            tvOrderProductName = itemView.findViewById(R.id.tvOrderProductName);
            tvOrderQuantity = itemView.findViewById(R.id.tvOrderQuantity);
            tvOrderPrice = itemView.findViewById(R.id.tvOrderPrice);
            tvOrderStatus = itemView.findViewById(R.id.tvOrderStatus);
            btnOrderDetail = itemView.findViewById(R.id.btnOrderDetail);
        }
    }
}
