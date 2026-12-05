
package  adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import android.net.Uri;
import com.example.studentmarketandroid.api.RetrofitClient;
import com.bumptech.glide.Glide;
import com.example.studentmarketandroid.R;
import com.example.studentmarketandroid.model.Product;

import java.text.DecimalFormat;

public class CheckoutAdapter extends RecyclerView.Adapter<CheckoutAdapter.ViewHolder> {

    private final Product product;

    public CheckoutAdapter(Product product) {
        this.product = product;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_checkout, parent, false);

        return new ViewHolder(view);
    }

    private String buildImageUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            return null;
        }
        imageUrl = imageUrl.trim();
        String baseUrl = RetrofitClient.getBaseUrl();
        if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
            Uri imageUri = Uri.parse(imageUrl);
            String host = imageUri.getHost();
            if ("localhost".equalsIgnoreCase(host)
                    || "127.0.0.1".equalsIgnoreCase(host)
                    || "10.0.2.2".equalsIgnoreCase(host)
                    || (host != null && host.endsWith(".trycloudflare.com"))) {
                String path = imageUri.getEncodedPath();
                String result = baseUrl
                        + (path == null ? "" : (path.startsWith("/") ? path.substring(1) : path));
                if (imageUri.getEncodedQuery() != null) {
                    result += "?" + imageUri.getEncodedQuery();
                }
                return result;
            }
            return imageUrl;
        }
        if (imageUrl.startsWith("/")) {
            imageUrl = imageUrl.substring(1);
        }
        return baseUrl + imageUrl;
    }

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder, int position) {

        holder.tvName.setText(product.name);

        DecimalFormat formatter = new DecimalFormat("#,###");

        holder.tvPrice.setText(
                formatter.format(product.price) + "đ"
        );

        holder.tvQuantity.setText("Số lượng: 1");

        if (product.imageUrl != null && !product.imageUrl.isEmpty()) {

            String imageUrl = buildImageUrl(product.imageUrl);

            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .centerCrop()
                    .into(holder.imgProduct);
        }
    }

    @Override
    public int getItemCount() {
        return 1;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        ImageView imgProduct;
        TextView tvName, tvPrice, tvQuantity;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            imgProduct = itemView.findViewById(R.id.imgCheckoutProduct);
            tvName = itemView.findViewById(R.id.tvCheckoutProductName);
            tvPrice = itemView.findViewById(R.id.tvCheckoutProductPrice);
            tvQuantity = itemView.findViewById(R.id.tvCheckoutProductQuantity);
        }
    }
}
