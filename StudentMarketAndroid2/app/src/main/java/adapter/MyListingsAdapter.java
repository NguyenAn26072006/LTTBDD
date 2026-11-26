
package  adapter;

import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.studentmarketandroid.R;
import com.example.studentmarketandroid.model.Product;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class MyListingsAdapter
        extends RecyclerView.Adapter<MyListingsAdapter.ProductViewHolder> {

    private final List<Product> productList;
    private final OnEditClickListener editListener;
    private final OnDeleteClickListener deleteListener;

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

        holder.tvProductStatus.setText(getStatusText(product.status));

        holder.tvProductMeta.setText("Mã tin #" + product.id);

        Glide.with(holder.itemView.getContext())
                .load(product.imageUrl)
                .placeholder(R.drawable.sm_image_placeholder)
                .error(R.drawable.sm_image_placeholder)
                .centerCrop()
                .into(holder.imgProduct);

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
                .setNegativeButton("Hủy", (dialog, which) -> dialog.dismiss())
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
        if (status == null) {
            return "Không xác định";
        }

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
        }
    }
}
