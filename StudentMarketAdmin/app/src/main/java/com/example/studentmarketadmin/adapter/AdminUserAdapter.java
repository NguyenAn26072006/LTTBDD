
package com.example.studentmarketadmin.adapter;

import android.app.AlertDialog;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentmarketadmin.AdminEditUserActivity;
import com.example.studentmarketadmin.AdminUserDetailActivity;
import com.example.studentmarketadmin.R;
import com.example.studentmarketadmin.api.RetrofitClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminUserAdapter
        extends RecyclerView.Adapter<AdminUserAdapter.UserViewHolder> {

    private final List<Map<String, Object>> userList;
    private final String adminUserId;
    private final Runnable onUserChanged;

    public AdminUserAdapter(
            List<Map<String, Object>> userList,
            String adminUserId,
            Runnable onUserChanged) {

        this.userList = userList;
        this.adminUserId = adminUserId;
        this.onUserChanged = onUserChanged;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_user, parent, false);

        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull UserViewHolder holder,
            int position) {

        Map<String, Object> user = userList.get(position);

        String name = getValue(user, "full_name");
        String email = getValue(user, "email");
        String role = getValue(user, "role");
        String status = getValue(user, "account_status");
        String userId = getValue(user, "id");

        holder.tvUserName.setText(name);
        holder.tvUserEmail.setText(email);

        holder.tvUserRole.setText(
                "ADMIN".equalsIgnoreCase(role)
                        ? "Quản trị viên"
                        : "Người dùng"
        );

        updateStatusDisplay(holder, status);

        // XEM CHI TIẾT
        holder.btnUserDetail.setOnClickListener(v -> {

            Intent intent = new Intent(
                    v.getContext(),
                    AdminUserDetailActivity.class
            );

            intent.putExtra("user", new HashMap<>(user));
            intent.putExtra("adminUserId", adminUserId);

            v.getContext().startActivity(intent);
        });

        // CHỈNH SỬA
        holder.btnUserEdit.setOnClickListener(v -> {

            Intent intent = new Intent(
                    v.getContext(),
                    AdminEditUserActivity.class
            );

            intent.putExtra("user", new HashMap<>(user));
            intent.putExtra("adminUserId", adminUserId);

            v.getContext().startActivity(intent);
        });

        // KIỂM TRA TÀI KHOẢN HIỆN TẠI
        boolean isLocked = "LOCKED".equalsIgnoreCase(status);

        boolean isSelf = adminUserId != null
                && !adminUserId.isEmpty()
                && adminUserId.equals(userId);

        holder.btnUserLock.setText(
                isSelf
                        ? "Tài khoản của bạn"
                        : (isLocked ? "Mở khóa" : "Khóa")
        );

        holder.btnUserLock.setEnabled(!isSelf);
        holder.btnUserLock.setTag(userId);

        // KHÓA / MỞ KHÓA
        holder.btnUserLock.setOnClickListener(v -> {

            if (isSelf) {
                Toast.makeText(
                        v.getContext(),
                        "Không thể tự khóa tài khoản của mình",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            String newStatus = isLocked ? "ACTIVE" : "LOCKED";

            String message = isLocked
                    ? "Bạn có chắc chắn muốn mở khóa tài khoản này?"
                    : "Bạn có chắc chắn muốn khóa tài khoản này?";

            new AlertDialog.Builder(v.getContext())
                    .setTitle(isLocked
                            ? "Xác nhận mở khóa"
                            : "Xác nhận khóa tài khoản")
                    .setMessage(message)
                    .setNegativeButton("Hủy", (dialog, which) ->
                            dialog.dismiss())
                    .setPositiveButton(
                            isLocked ? "Mở khóa" : "Khóa",
                            (dialog, which) ->
                                    updateUserStatus(
                                            user,
                                            userId,
                                            newStatus,
                                            v
                                    )
                    )
                    .show();
        });
    }

    // =========================
    // CẬP NHẬT TRẠNG THÁI
    // =========================
    private void updateUserStatus(
            Map<String, Object> user,
            String userId,
            String newStatus,
            View view) {

        int id;

        try {
            id = (int) Double.parseDouble(userId);

        } catch (NumberFormatException e) {

            Toast.makeText(
                    view.getContext(),
                    "ID người dùng không hợp lệ",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Map<String, String> request = new HashMap<>();
        request.put("account_status", newStatus);

        // Tạm khóa nút của đúng tài khoản đang thao tác
        RecyclerView recyclerView =
                (RecyclerView) view.getParent().getParent();

        UserViewHolder targetHolder = null;

        if (recyclerView != null) {
            RecyclerView.ViewHolder found =
                    recyclerView.findViewHolderForAdapterPosition(
                            recyclerView.getChildAdapterPosition(
                                    (View) view.getParent()
                            )
                    );

            if (found instanceof UserViewHolder) {
                targetHolder = (UserViewHolder) found;
            }
        }

        if (targetHolder != null) {
            targetHolder.btnUserLock.setEnabled(false);
        }

        RetrofitClient.getApiService()
                .updateUserStatus(id, request)
                .enqueue(new Callback<Map<String, Object>>() {

                    @Override
                    public void onResponse(
                            Call<Map<String, Object>> call,
                            Response<Map<String, Object>> response) {

                        if (!response.isSuccessful()) {

                            Toast.makeText(
                                    view.getContext(),
                                    "Không thể cập nhật trạng thái. Mã lỗi: "
                                            + response.code(),
                                    Toast.LENGTH_SHORT
                            ).show();

                            notifyDataSetChanged();
                            return;
                        }

                        user.put("account_status", newStatus);

                        Toast.makeText(
                                view.getContext(),
                                newStatus.equals("LOCKED")
                                        ? "Đã khóa tài khoản"
                                        : "Đã mở khóa tài khoản",
                                Toast.LENGTH_SHORT
                        ).show();

                        if (onUserChanged != null) {
                            onUserChanged.run();
                        }

                    }

                    @Override
                    public void onFailure(
                            Call<Map<String, Object>> call,
                            Throwable t) {

                        Toast.makeText(
                                view.getContext(),
                                "Lỗi kết nối: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        notifyDataSetChanged();
                    }
                });
    }

    // =========================
    // HIỂN THỊ TRẠNG THÁI
    // =========================
    private void updateStatusDisplay(
            UserViewHolder holder,
            String status) {

        if ("LOCKED".equalsIgnoreCase(status)) {

            holder.tvUserStatus.setText("● Đã khóa");
            holder.tvUserStatus.setTextColor(
                    holder.itemView.getContext()
                            .getColor(R.color.admin_red)
            );

        } else if ("PENDING".equalsIgnoreCase(status)) {

            holder.tvUserStatus.setText("● Chờ duyệt");
            holder.tvUserStatus.setTextColor(
                    holder.itemView.getContext()
                            .getColor(R.color.admin_orange)
            );

        } else {

            holder.tvUserStatus.setText("● Hoạt động");
            holder.tvUserStatus.setTextColor(
                    holder.itemView.getContext()
                            .getColor(R.color.admin_green)
            );
        }
    }

    private String getValue(
            Map<String, Object> user,
            String key) {

        Object value = user.get(key);

        return value == null
                ? ""
                : String.valueOf(value);
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    // =========================
    // VIEW HOLDER
    // =========================
    public static class UserViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvUserName;
        TextView tvUserEmail;
        TextView tvUserRole;
        TextView tvUserStatus;

        Button btnUserDetail;
        Button btnUserEdit;
        Button btnUserLock;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);

            tvUserName = itemView.findViewById(R.id.tvUserName);
            tvUserEmail = itemView.findViewById(R.id.tvUserEmail);
            tvUserRole = itemView.findViewById(R.id.tvUserRole);
            tvUserStatus = itemView.findViewById(R.id.tvUserStatus);

            btnUserDetail = itemView.findViewById(R.id.btnUserDetail);
            btnUserEdit = itemView.findViewById(R.id.btnUserEdit);
            btnUserLock = itemView.findViewById(R.id.btnUserLock);
        }
    }
}
