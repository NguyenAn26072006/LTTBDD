
package adapter;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.studentmarketandroid.ProductDetailActivity;
import com.example.studentmarketandroid.R;
import com.example.studentmarketandroid.api.ApiService;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.example.studentmarketandroid.model.Product;

import java.text.DecimalFormat;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private List<Product> productList;

    private Set<Integer> favoriteIds = new HashSet<>();
    private Set<Integer> pendingIds = new HashSet<>();

    private boolean favoritesLoaded = false;

    public ProductAdapter(List<Product> productList) {
        this.productList = productList;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product_card, parent, false);

        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ProductViewHolder holder, int position) {

        Product product = productList.get(position);
        Context context = holder.itemView.getContext();

        // Tải danh sách yêu thích ban đầu
        loadFavorites(context);

        holder.tvProductName.setText(product.name);

        DecimalFormat formatter = new DecimalFormat("#,###");
        holder.tvProductPrice.setText(
                formatter.format(product.price) + "₫"
        );

        holder.tvProductCondition.setText(
                product.productCondition == null
                        ? "Chưa rõ tình trạng"
                        : product.productCondition
        );

        holder.tvProductSeller.setText(
                "Người bán #" + product.sellerId
        );

        holder.tvProductStatus.setText(
                product.status == null
                        ? "Chưa rõ trạng thái"
                        : product.status
        );


        // Hiển thị ảnh sản phẩm
        String imageUrl = product.imageUrl;

        if (imageUrl != null && !imageUrl.trim().isEmpty()) {

            String fullImageUrl = buildImageUrl(imageUrl);

            Glide.with(context)
                    .load(fullImageUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .centerCrop()
                    .into(holder.imgProduct);

        } else {
            Glide.with(context)
                    .load(android.R.drawable.ic_menu_gallery)
                    .into(holder.imgProduct);
        }

        // Hiển thị trạng thái trái tim
        updateFavoriteIcon(holder, product.id);

        // Bấm trái tim để thêm hoặc xóa yêu thích
        holder.btnFavorite.setOnClickListener(v -> {
            toggleFavorite(context, product, holder);
        });

        // Bấm sản phẩm để mở chi tiết
        holder.itemView.setOnClickListener(v -> {

            Intent intent = new Intent(
                    context,
                    ProductDetailActivity.class
            );

            intent.putExtra("product_id", product.id);
            context.startActivity(intent);
        });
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

    private void loadFavorites(Context context) {

        if (favoritesLoaded) return;

        favoritesLoaded = true;

        int userId = getUserId(context);

        ApiService apiService = RetrofitClient.getApiService();

        apiService.getFavorites(userId).enqueue(
                new Callback<List<Product>>() {

                    @Override
                    public void onResponse(
                            Call<List<Product>> call,
                            Response<List<Product>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            favoriteIds.clear();

                            for (Product product : response.body()) {
                                favoriteIds.add(product.id);
                            }

                            notifyDataSetChanged();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Product>> call,
                            Throwable t) {
                        favoritesLoaded = false;
                    }
                }
        );
    }

    private void toggleFavorite(
            Context context,
            Product product,
            ProductViewHolder holder) {

        int userId = getUserId(context);
        int productId = product.id;

        if (pendingIds.contains(productId)) return;

        pendingIds.add(productId);

        ApiService apiService = RetrofitClient.getApiService();

        if (favoriteIds.contains(productId)) {

            // Đang yêu thích -> xóa
            apiService.removeFavorite(userId, productId).enqueue(
                    new Callback<java.util.Map<String, Object>>() {

                        @Override
                        public void onResponse(
                                Call<java.util.Map<String, Object>> call,
                                Response<java.util.Map<String, Object>> response) {

                            pendingIds.remove(productId);

                            if (response.isSuccessful()) {

                                favoriteIds.remove(productId);
                                notifyDataSetChanged();

                                Toast.makeText(
                                        context,
                                        "Đã xóa khỏi yêu thích",
                                        Toast.LENGTH_SHORT
                                ).show();

                            } else {
                                Toast.makeText(
                                        context,
                                        "Không thể xóa yêu thích",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }

                        @Override
                        public void onFailure(
                                Call<java.util.Map<String, Object>> call,
                                Throwable t) {

                            pendingIds.remove(productId);

                            Toast.makeText(
                                    context,
                                    "Lỗi kết nối máy chủ",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
            );

        } else {

            // Chưa yêu thích -> thêm
            apiService.addFavorite(userId, productId).enqueue(
                    new Callback<java.util.Map<String, Object>>() {

                        @Override
                        public void onResponse(
                                Call<java.util.Map<String, Object>> call,
                                Response<java.util.Map<String, Object>> response) {

                            pendingIds.remove(productId);

                            if (response.isSuccessful()) {

                                favoriteIds.add(productId);
                                notifyDataSetChanged();

                                Toast.makeText(
                                        context,
                                        "Đã thêm vào yêu thích",
                                        Toast.LENGTH_SHORT
                                ).show();

                            } else {
                                Toast.makeText(
                                        context,
                                        "Không thể thêm yêu thích",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }

                        @Override
                        public void onFailure(
                                Call<java.util.Map<String, Object>> call,
                                Throwable t) {

                            pendingIds.remove(productId);

                            Toast.makeText(
                                    context,
                                    "Lỗi kết nối máy chủ",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
            );
        }
    }

    private void updateFavoriteIcon(
            ProductViewHolder holder, int productId) {

        if (favoriteIds.contains(productId)) {
            holder.btnFavorite.setText("♥");
        } else {
            holder.btnFavorite.setText("♡");
        }
    }

    private int getUserId(Context context) {

        SharedPreferences preferences =
                context.getSharedPreferences(
                        "StudentMarket",
                        Context.MODE_PRIVATE
                );

        return preferences.getInt("userId", 3);
    }

    @Override
    public int getItemCount() {
        return productList == null ? 0 : productList.size();
    }

    public static class ProductViewHolder
            extends RecyclerView.ViewHolder {

        ImageView imgProduct;
        TextView tvProductCondition;
        TextView tvProductPrice;
        TextView tvProductName;
        TextView tvProductSeller;
        TextView tvProductStatus;
        TextView btnFavorite;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);

            imgProduct = itemView.findViewById(R.id.imgProduct);
            tvProductCondition = itemView.findViewById(R.id.tvProductCondition);
            tvProductPrice = itemView.findViewById(R.id.tvProductPrice);
            tvProductName = itemView.findViewById(R.id.tvProductName);
            tvProductSeller = itemView.findViewById(R.id.tvProductSeller);
            tvProductStatus = itemView.findViewById(R.id.tvProductStatus);
            btnFavorite = itemView.findViewById(R.id.btnFavorite);
        }
    }
}
