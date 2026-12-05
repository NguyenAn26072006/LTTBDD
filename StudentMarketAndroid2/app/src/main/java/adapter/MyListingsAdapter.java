
package adapter;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.studentmarketandroid.Order;
import com.example.studentmarketandroid.R;
import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Product;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MyListingsAdapter
        extends RecyclerView.Adapter<MyListingsAdapter.ProductViewHolder> {

    private final List<Product> productList;
    private final OnEditClickListener editListener;
    private final OnDeleteClickListener deleteListener;

    private List<Order> orderList = new ArrayList<>();

    public interface OnEditClickListener {
        void onEdit(Product product);
    }

    public interface OnDeleteClickListener {
        void onDelete(Product product);
    }

    public MyListingsAdapter(
            List<Product> productList,
            OnEditClickListener editListener,
            OnDeleteClickListener deleteListener
    ) {
        this.productList = productList;
        this.editListener = editListener;
        this.deleteListener = deleteListener;
    }

    // Nhận danh sách đơn hàng từ Activity
    public void setOrders(List<Order> orders) {
        orderList.clear();

        if (orders != null) {
            orderList.addAll(orders);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_my_listing, parent, false);

        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ProductViewHolder holder,
            int position
    ) {
        Product product = productList.get(position);

        holder.tvProductName.setText(product.name);

        NumberFormat formatter = NumberFormat.getInstance(
                new Locale("vi", "VN")
        );

        holder.tvProductPrice.setText(
                formatter.format(product.price) + "₫"
        );

        holder.tvProductMeta.setText("Mã tin #" + product.id);

        String imageUrl = buildImageUrl(product.imageUrl);

        Glide.with(holder.itemView.getContext())
                .load(imageUrl)
                .placeholder(R.drawable.sm_image_placeholder)
                .error(R.drawable.sm_image_placeholder)
                .centerCrop()
                .into(holder.imgProduct);

        holder.tvProductStatus.setText(getStatusText(product.status));

        // Tìm đơn hàng thuộc sản phẩm hiện tại
        Order order = findOrder(product.id);

        if (order != null && !"CANCELLED".equals(order.orderStatus)) {

            holder.tvProductStatus.setText(
                    getOrderStatusText(order.orderStatus)
            );

            holder.btnOrderAction.setVisibility(View.VISIBLE);
            holder.btnOrderAction.setEnabled(true);
            holder.btnOrderAction.setText(
                    getActionText(order)
            );

            holder.btnOrderAction.setOnClickListener(v -> {
                confirmAndUpdateOrder(holder, order);
            });

        } else {
            holder.btnOrderAction.setVisibility(View.GONE);
            holder.btnOrderAction.setOnClickListener(null);
        }

        // Nút sửa
        holder.btnEditListing.setOnClickListener(v -> {
            if (editListener != null) {
                editListener.onEdit(product);
            }
        });

        // Nút xóa
        holder.btnDeleteListing.setOnClickListener(v -> {
            showDeleteDialog(holder, product);
        });

        // Menu ba chấm
        holder.btnMore.setOnClickListener(v -> {
            showOptionDialog(holder, product);
        });
    }

    // Tìm đơn hàng theo productId
    private Order findOrder(int productId) {

        Order cancelledOrder = null;

        for (Order order : orderList) {

            if (order.productId == productId) {

                if (!"CANCELLED".equals(order.orderStatus)) {
                    return order;
                }

                cancelledOrder = order;
            }
        }

        return cancelledOrder;
    }

    // Nội dung nút theo trạng thái đơn hàng
    private String getActionText(Order order) {

        if (order.orderStatus == null) return "";

        switch (order.orderStatus) {
            case "PENDING":
                return "Xác nhận đơn hàng";

            case "CONFIRMED":
                return "Bắt đầu chuẩn bị";

            case "PREPARING":
                if ("SHIPPING".equalsIgnoreCase(order.deliveryMethod)) {
                    return "Bắt đầu giao hàng";
                }
                return "Sẵn sàng cho người mua nhận";

            case "SHIPPING":
                return "Đang giao hàng";

            case "READY_FOR_PICKUP":
                return "Chờ người mua nhận";

            case "COMPLETED":
                return "Đã bán";

            default:
                return "";
        }
    }

    private String getOrderStatusText(String status) {

        if (status == null) return "Không xác định";

        switch (status) {
            case "PENDING":
                return "Có đơn hàng - Chờ xác nhận";

            case "CONFIRMED":
                return "Đã xác nhận đơn";

            case "PREPARING":
                return "Đang chuẩn bị hàng";

            case "SHIPPING":
                return "Đang giao hàng";

            case "READY_FOR_PICKUP":
                return "Chờ người mua đến nhận";

            case "COMPLETED":
                return "Đã bán";

            default:
                return status;
        }
    }

    // Xác nhận trước khi cập nhật trạng thái
    private void confirmAndUpdateOrder(
            ProductViewHolder holder,
            Order order
    ) {
        String nextStatus = getNextStatus(order);

        if (nextStatus == null) {
            return;
        }

        String message;

        if ("CONFIRMED".equals(nextStatus)) {
            message = "Bạn có chắc chắn muốn xác nhận đơn hàng này?";
        } else if ("PREPARING".equals(nextStatus)) {
            message = "Bạn bắt đầu chuẩn bị sản phẩm này nhé?";
        } else if ("SHIPPING".equals(nextStatus)) {
            message = "Xác nhận bắt đầu giao hàng?";
        } else {
            message = "Xác nhận sản phẩm đã sẵn sàng cho người mua đến nhận?";
        }

        new AlertDialog.Builder(holder.itemView.getContext())
                .setTitle("Cập nhật đơn hàng")
                .setMessage(message)
                .setNegativeButton("Hủy", (dialog, which) ->
                        dialog.dismiss())
                .setPositiveButton("Xác nhận", (dialog, which) ->
                        updateOrderStatus(holder, order, nextStatus))
                .show();
    }

    // Xác định trạng thái tiếp theo
    private String getNextStatus(Order order) {

        if (order.orderStatus == null) return null;

        switch (order.orderStatus) {

            case "PENDING":
                return "CONFIRMED";

            case "CONFIRMED":
                return "PREPARING";

            case "PREPARING":
                if ("SHIPPING".equalsIgnoreCase(order.deliveryMethod)) {
                    return "SHIPPING";
                }
                return "READY_FOR_PICKUP";

            default:
                // Người bán không được tự hoàn tất đơn
                return null;
        }
    }

    // Gọi API cập nhật đơn hàng
    private void updateOrderStatus(
            ProductViewHolder holder,
            Order order,
            String nextStatus
    ) {
        Context context = holder.itemView.getContext();

        SharedPreferences preferences = context.getSharedPreferences(
                "StudentMarket",
                Context.MODE_PRIVATE
        );

        int sellerId = preferences.getInt("userId", -1);

        if (sellerId <= 0) {
            Toast.makeText(
                    context,
                    "Không tìm thấy tài khoản người bán",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        holder.btnOrderAction.setEnabled(false);

        Map<String, Object> request = new HashMap<>();
        request.put("sellerId", sellerId);
        request.put("status", nextStatus);

        ApiService apiService = RetrofitClient.getApiService();

        apiService.updateOrderStatus(order.orderId, request)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response
                    ) {

                        if (response.isSuccessful()) {

                            order.orderStatus = nextStatus;

                            notifyItemChanged(
                                    holder.getBindingAdapterPosition()
                            );

                            Toast.makeText(
                                    context,
                                    "Đã cập nhật đơn hàng",
                                    Toast.LENGTH_SHORT
                            ).show();

                        } else {

                            holder.btnOrderAction.setEnabled(true);

                            Toast.makeText(
                                    context,
                                    "Không thể cập nhật đơn hàng. Mã lỗi: "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t
                    ) {

                        holder.btnOrderAction.setEnabled(true);

                        Toast.makeText(
                                context,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void showDeleteDialog(
            ProductViewHolder holder,
            Product product
    ) {
        new AlertDialog.Builder(holder.itemView.getContext())
                .setTitle("Xóa tin đăng?")
                .setMessage(
                        "Bạn có chắc chắn muốn xóa sản phẩm \""
                                + product.name + "\" không?"
                )
                .setNegativeButton("Hủy", (dialog, which) ->
                        dialog.dismiss())
                .setPositiveButton("Xóa", (dialog, which) -> {
                    if (deleteListener != null) {
                        deleteListener.onDelete(product);
                    }
                })
                .show();
    }

    private void showOptionDialog(
            ProductViewHolder holder,
            Product product
    ) {
        String[] options = {"Sửa sản phẩm", "Xóa sản phẩm"};

        new AlertDialog.Builder(holder.itemView.getContext())
                .setTitle("Quản lý tin đăng")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        if (editListener != null) {
                            editListener.onEdit(product);
                        }
                    } else {
                        showDeleteDialog(holder, product);
                    }
                })
                .show();
    }

    private String getStatusText(String status) {

        if (status == null) return "Không xác định";

        switch (status.toUpperCase()) {
            case "AVAILABLE":
                return "Đang bán";

            case "RESERVED":
                return "Đang giữ";

            case "SOLD":
                return "Đã bán";

            case "HIDDEN":
                return "Tạm ẩn";

            default:
                return status;
        }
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

    @Override
    public int getItemCount() {
        return productList == null ? 0 : productList.size();
    }

    public static class ProductViewHolder
            extends RecyclerView.ViewHolder {

        ImageView imgProduct;
        TextView tvProductName;
        TextView tvProductPrice;
        TextView tvProductStatus;
        TextView tvProductMeta;

        ImageButton btnMore;
        Button btnEditListing;
        Button btnDeleteListing;
        Button btnOrderAction;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);

            imgProduct = itemView.findViewById(R.id.imgProduct);
            tvProductName = itemView.findViewById(R.id.tvProductName);
            tvProductPrice = itemView.findViewById(R.id.tvProductPrice);
            tvProductStatus = itemView.findViewById(R.id.tvProductStatus);
            tvProductMeta = itemView.findViewById(R.id.tvProductMeta);

            btnMore = itemView.findViewById(R.id.btnMore);
            btnEditListing = itemView.findViewById(R.id.btnEditListing);
            btnDeleteListing = itemView.findViewById(R.id.btnDeleteListing);
            btnOrderAction = itemView.findViewById(R.id.btnOrderAction);
        }
    }
}
