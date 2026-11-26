
package  adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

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

            String imageUrl = "http://10.0.2.2:8080" + product.imageUrl;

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
