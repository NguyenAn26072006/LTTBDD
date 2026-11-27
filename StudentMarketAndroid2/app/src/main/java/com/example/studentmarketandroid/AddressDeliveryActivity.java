
package com.example.studentmarketandroid;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AddressDeliveryActivity extends AppCompatActivity {

    private EditText edtRecipientName;
    private EditText edtRecipientPhone;
    private EditText edtProvince;
    private EditText edtDistrict;
    private EditText edtWard;
    private EditText edtAddressDetail;

    private Button btnContinuePayment;

    private int productId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_address_delivery);

        // Ánh xạ các ô nhập liệu
        edtRecipientName = findViewById(R.id.edtRecipientName);
        edtRecipientPhone = findViewById(R.id.edtRecipientPhone);
        edtProvince = findViewById(R.id.edtProvince);
        edtDistrict = findViewById(R.id.edtDistrict);
        edtWard = findViewById(R.id.edtWard);
        edtAddressDetail = findViewById(R.id.edtAddressDetail);

        btnContinuePayment = findViewById(R.id.btnContinuePayment);

        // Nhận mã sản phẩm từ trang trước
        productId = getIntent().getIntExtra("product_id", -1);

        if (productId == -1) {
            Toast.makeText(this,
                    "Không tìm thấy sản phẩm",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnContinuePayment.setOnClickListener(v -> continuePayment());
    }

    private void continuePayment() {

        String recipientName = edtRecipientName.getText().toString().trim();
        String phone = edtRecipientPhone.getText().toString().trim();

        String province = edtProvince.getText().toString().trim();
        String district = edtDistrict.getText().toString().trim();
        String ward = edtWard.getText().toString().trim();
        String addressDetail = edtAddressDetail.getText().toString().trim();

        // Kiểm tra thông tin bắt buộc
        if (recipientName.isEmpty()
                || phone.isEmpty()
                || province.isEmpty()
                || district.isEmpty()
                || ward.isEmpty()
                || addressDetail.isEmpty()) {

            Toast.makeText(this,
                    "Vui lòng nhập đầy đủ thông tin nhận hàng",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Kiểm tra số điện thoại
        String phoneNumber = phone.replaceAll("\\D", "");

        if (phoneNumber.length() < 9 || phoneNumber.length() > 11) {
            edtRecipientPhone.setError("Số điện thoại không hợp lệ");
            edtRecipientPhone.requestFocus();
            return;
        }

        // Ghép địa chỉ hoàn chỉnh
        String fullAddress = addressDetail
                + ", " + ward
                + ", " + district
                + ", " + province;

        // Chuyển sang trang thanh toán
        Intent intent = new Intent(
                AddressDeliveryActivity.this,
                PaymentActivity.class
        );

        intent.putExtra("product_id", productId);
        intent.putExtra("recipientName", recipientName);
        intent.putExtra("phone", phone);
        intent.putExtra("addressDetail", fullAddress);

        startActivity(intent);
    }
}
