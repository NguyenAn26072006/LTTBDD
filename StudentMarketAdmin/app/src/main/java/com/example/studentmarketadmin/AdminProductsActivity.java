
package com.example.studentmarketadmin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.studentmarketadmin.api.RetrofitClient;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminProductsActivity extends AppCompatActivity {

    private TextView tvProductSummary;
    private EditText edtSearchProduct;
    private RadioGroup rgProductFilter;
    private Spinner spProductSort;
    private RecyclerView rvProducts;

    private ProductAdapter adapter;

    private final List<Map<String, Object>> allProducts =
            new ArrayList<>();

    private final List<Map<String, Object>> displayedProducts =
            new ArrayList<>();

    private String currentSearch = "";
    private String currentFilter = "ALL";

    // Nhận kết quả khi quay về từ màn hình chi tiết
    private final ActivityResultLauncher<Intent> productDetailLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            loadProducts();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_products);

        tvProductSummary = findViewById(R.id.tvAdminProductSummary);
        edtSearchProduct = findViewById(R.id.edtSearchAdminProduct);
        rgProductFilter = findViewById(R.id.rgAdminProductFilter);
        spProductSort = findViewById(R.id.spAdminProductSort);
        rvProducts = findViewById(R.id.rvAdminProducts);

        rvProducts.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new ProductAdapter(displayedProducts);
        rvProducts.setAdapter(adapter);

        setupSort();
        setupSearch();
        setupFilter();

        loadProducts();
    }

    private void setupSort() {

        String[] sortOptions = {
                "Mới nhất",
                "Giá thấp đến cao",
                "Giá cao đến thấp",
                "Tên A-Z"
        };

        ArrayAdapter<String> sortAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        sortOptions
                );

        sortAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spProductSort.setAdapter(sortAdapter);

        spProductSort.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        filterAndDisplayProducts();
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {
                    }
                }
        );
    }

    private void setupSearch() {

        edtSearchProduct.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                currentSearch = s.toString().trim();
                filterAndDisplayProducts();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void setupFilter() {

        rgProductFilter.setOnCheckedChangeListener(
                (group, checkedId) -> {

                    if (checkedId == R.id.rbProductPending) {
                        currentFilter = "PENDING";

                    } else if (checkedId == R.id.rbProductActive) {
                        currentFilter = "AVAILABLE";

                    } else if (checkedId == R.id.rbProductHidden) {
                        currentFilter = "HIDDEN";

                    } else {
                        currentFilter = "ALL";
                    }

                    filterAndDisplayProducts();
                }
        );
    }

    // Lấy toàn bộ sản phẩm từ API quản trị
    private void loadProducts() {

        tvProductSummary.setText("Đang tải danh sách sản phẩm...");

        RetrofitClient.getApiService()
                .getAdminProducts()
                .enqueue(new Callback<List<Map<String, Object>>>() {

                    @Override
                    public void onResponse(
                            Call<List<Map<String, Object>>> call,
                            Response<List<Map<String, Object>>> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            allProducts.clear();
                            allProducts.addAll(response.body());

                            updateSummary();
                            filterAndDisplayProducts();

                        } else {

                            tvProductSummary.setText(
                                    "Không thể tải danh sách sản phẩm"
                            );

                            Toast.makeText(
                                    AdminProductsActivity.this,
                                    "Lỗi API: " + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Map<String, Object>>> call,
                            Throwable t) {

                        tvProductSummary.setText(
                                "Không thể kết nối máy chủ"
                        );

                        Toast.makeText(
                                AdminProductsActivity.this,
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void updateSummary() {

        int total = allProducts.size();
        int pending = 0;

        for (Map<String, Object> product : allProducts) {

            if ("PENDING".equalsIgnoreCase(
                    getValue(product, "status"))) {
                pending++;
            }
        }

        tvProductSummary.setText(
                total + " sản phẩm · " + pending + " chờ duyệt"
        );
    }

    private void filterAndDisplayProducts() {

        displayedProducts.clear();

        for (Map<String, Object> product : allProducts) {

            String name = getValue(product, "name");
            String seller = getSellerName(product);
            String status = getValue(product, "status");

            boolean matchesSearch =
                    name.toLowerCase().contains(
                            currentSearch.toLowerCase()
                    )
                            || seller.toLowerCase().contains(
                            currentSearch.toLowerCase()
                    );

            boolean matchesFilter =
                    "ALL".equals(currentFilter)
                            || currentFilter.equalsIgnoreCase(status);

            if (matchesSearch && matchesFilter) {
                displayedProducts.add(product);
            }
        }

        sortProducts();
        adapter.notifyDataSetChanged();
    }

    private void sortProducts() {

        int position = spProductSort.getSelectedItemPosition();

        if (position == 1) {

            Collections.sort(
                    displayedProducts,
                    Comparator.comparingDouble(this::getPrice)
            );

        } else if (position == 2) {

            Collections.sort(
                    displayedProducts,
                    (p1, p2) -> Double.compare(
                            getPrice(p2),
                            getPrice(p1)
                    )
            );

        } else if (position == 3) {

            Collections.sort(
                    displayedProducts,
                    (p1, p2) -> getValue(p1, "name")
                            .compareToIgnoreCase(
                                    getValue(p2, "name")
                            )
            );

        } else {

            Collections.sort(
                    displayedProducts,
                    (p1, p2) -> Integer.compare(
                            getId(p2),
                            getId(p1)
                    )
            );
        }
    }

    private String getValue(
            Map<String, Object> product,
            String key) {

        Object value = product.get(key);

        return value == null ? "" : String.valueOf(value);
    }

    private String getSellerName(Map<String, Object> product) {

        String seller = getValue(product, "seller_name");

        if (!seller.isEmpty()) {
            return seller;
        }

        return "ID người bán: " +
                getValue(product, "seller_id");
    }

    private double getPrice(Map<String, Object> product) {

        try {
            return Double.parseDouble(
                    getValue(product, "price")
            );
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private int getId(Map<String, Object> product) {

        try {
            return (int) Double.parseDouble(
                    getValue(product, "id")
            );
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // Lấy đường dẫn ảnh sản phẩm
    private String getProductImageUrl(
            Map<String, Object> product) {

        String image = getValue(product, "cover_image_url");

        if (image.isEmpty()) {
            image = getValue(product, "image_url");
        }

        if (image.isEmpty()) {
            return "";
        }

        if (image.startsWith("http://")
                || image.startsWith("https://")) {
            return image;
        }

        if (!image.startsWith("/")) {
            image = "/" + image;
        }

        return RetrofitClient.getBaseUrl() + image.substring(1);
    }

    // Mở màn hình chi tiết sản phẩm
    private void openProductDetail(Map<String, Object> product) {

        Intent intent = new Intent(
                AdminProductsActivity.this,
                AdminProductDetailActivity.class
        );

        intent.putExtra("product_id", getId(product));
        intent.putExtra("product_name", getValue(product, "name"));
        intent.putExtra("product_price", getValue(product, "price"));
        intent.putExtra("seller_name", getSellerName(product));

        String category = getValue(product, "category_name");

        if (category.isEmpty()) {
            category = "ID danh mục: " +
                    getValue(product, "category_id");
        }

        intent.putExtra("category_name", category);

        intent.putExtra(
                "product_condition",
                getValue(product, "product_condition")
        );

        intent.putExtra(
                "product_status",
                getValue(product, "status")
        );

        intent.putExtra(
                "product_description",
                getValue(product, "description")
        );

        intent.putExtra(
                "product_image",
                getProductImageUrl(product)
        );

        // Mở màn hình chi tiết và nhận kết quả khi quay lại
        productDetailLauncher.launch(intent);
    }

    // Adapter sản phẩm
    private class ProductAdapter
            extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

        private final List<Map<String, Object>> products;

        ProductAdapter(List<Map<String, Object>> products) {
            this.products = products;
        }

        @Override
        public ProductViewHolder onCreateViewHolder(
                ViewGroup parent,
                int viewType) {

            View view = LayoutInflater.from(parent.getContext())
                    .inflate(
                            R.layout.item_admin_product,
                            parent,
                            false
                    );

            return new ProductViewHolder(view);
        }

        @Override
        public void onBindViewHolder(
                ProductViewHolder holder,
                int position) {

            Map<String, Object> product = products.get(position);

            holder.tvName.setText(
                    getValue(product, "name")
            );

            holder.tvSeller.setText(
                    "Người bán: " + getSellerName(product)
            );

            NumberFormat formatter =
                    NumberFormat.getInstance(new Locale("vi", "VN"));

            holder.tvPrice.setText(
                    formatter.format(getPrice(product)) + "đ"
            );

            String status = getValue(product, "status");

            if ("PENDING".equalsIgnoreCase(status)) {

                holder.tvStatus.setText("● Chờ duyệt");
                holder.tvStatus.setTextColor(
                        getColor(R.color.admin_orange)
                );

            } else if ("AVAILABLE".equalsIgnoreCase(status)) {

                holder.tvStatus.setText("● Đang bán");
                holder.tvStatus.setTextColor(
                        getColor(R.color.admin_green)
                );

            } else if ("HIDDEN".equalsIgnoreCase(status)) {

                holder.tvStatus.setText("● Đã ẩn");
                holder.tvStatus.setTextColor(
                        getColor(R.color.admin_red)
                );

            } else if ("SOLD".equalsIgnoreCase(status)) {

                holder.tvStatus.setText("● Đã bán");
                holder.tvStatus.setTextColor(
                        getColor(R.color.admin_muted)
                );

            } else if ("RESERVED".equalsIgnoreCase(status)) {

                holder.tvStatus.setText("● Đã đặt trước");
                holder.tvStatus.setTextColor(
                        getColor(R.color.admin_blue)
                );

            } else {

                holder.tvStatus.setText("● " + status);
                holder.tvStatus.setTextColor(
                        getColor(R.color.admin_muted)
                );
            }

            // Tải ảnh sản phẩm
            String imageUrl = getProductImageUrl(product);

            Glide.with(holder.ivProduct)
                    .load(imageUrl.isEmpty() ? null : imageUrl)
                    .placeholder(R.drawable.admin_avatar)
                    .error(R.drawable.admin_avatar)
                    .centerCrop()
                    .into(holder.ivProduct);

            // Nhấn vào sản phẩm để xem chi tiết
            holder.itemView.setOnClickListener(v -> {

                int currentPosition =
                        holder.getBindingAdapterPosition();

                if (currentPosition != RecyclerView.NO_POSITION) {
                    openProductDetail(products.get(currentPosition));
                }
            });

            // Nút thao tác hiện tại
            holder.btnMore.setOnClickListener(v ->
                    Toast.makeText(
                            AdminProductsActivity.this,
                            "Chức năng thao tác sản phẩm sẽ được triển khai sau",
                            Toast.LENGTH_SHORT
                    ).show()
            );
        }

        @Override
        public int getItemCount() {
            return products.size();
        }

        class ProductViewHolder extends RecyclerView.ViewHolder {

            ImageView ivProduct;
            TextView tvName;
            TextView tvSeller;
            TextView tvPrice;
            TextView tvStatus;
            TextView btnMore;

            ProductViewHolder(View itemView) {
                super(itemView);

                ivProduct = itemView.findViewById(
                        R.id.ivAdminProduct
                );

                tvName = itemView.findViewById(
                        R.id.tvAdminProductName
                );

                tvSeller = itemView.findViewById(
                        R.id.tvAdminProductSeller
                );

                tvPrice = itemView.findViewById(
                        R.id.tvAdminProductPrice
                );

                tvStatus = itemView.findViewById(
                        R.id.tvAdminProductStatus
                );

                btnMore = itemView.findViewById(
                        R.id.btnAdminProductMore
                );
            }
        }
    }
}
