
package com.example.studentmarketandroid;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.slider.RangeSlider;

import java.util.List;

public class FilterActivity extends AppCompatActivity {

    private EditText edtMinPrice, edtMaxPrice;
    private RangeSlider rangePrice;
    private RadioGroup rgCondition;

    private Button btnApplyFilter, btnResetBottom;
    private TextView btnResetFilter;

    private boolean updating = false;

    private static final float MIN_VALUE = 0f;
    private static final float MAX_VALUE = 100000000f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activiti_fiter);
        TextView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());
        edtMinPrice = findViewById(R.id.edtMinPrice);
        edtMaxPrice = findViewById(R.id.edtMaxPrice);
        rangePrice = findViewById(R.id.rangePrice);
        rgCondition = findViewById(R.id.rgCondition);

        btnApplyFilter = findViewById(R.id.btnApplyFilter);
        btnResetBottom = findViewById(R.id.btnResetBottom);
        btnResetFilter = findViewById(R.id.btnResetFilter);

        // Tạo ID cho các RadioButton nếu chưa có
        for (int i = 0; i < rgCondition.getChildCount(); i++) {
            View child = rgCondition.getChildAt(i);
            if (child.getId() == View.NO_ID) {
                child.setId(View.generateViewId());
            }
        }

        // Khởi tạo giá
        rangePrice.setValues(MIN_VALUE, MAX_VALUE);
        updatePriceText(MIN_VALUE, MAX_VALUE);

        // Kéo thanh trượt
        rangePrice.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser || updating) return;

            List<Float> values = rangePrice.getValues();

            updating = true;
            updatePriceText(values.get(0), values.get(1));
            updating = false;
        });

        // Tự động định dạng giá khi nhập
        addPriceWatcher(edtMinPrice);
        addPriceWatcher(edtMaxPrice);

        btnResetFilter.setOnClickListener(v -> resetFilter());
        btnResetBottom.setOnClickListener(v -> resetFilter());
        btnApplyFilter.setOnClickListener(v -> applyFilter());
    }

    // Định dạng 100000 thành 100.000
    private String formatPrice(String price) {
        String digits = price.replaceAll("[^0-9]", "");

        if (digits.isEmpty()) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) {
                result.append(".");
            }
            result.append(digits.charAt(i));
        }

        return result.toString();
    }

    // Chuyển 100.000 thành 100000
    private double parsePrice(String price) {
        String digits = price.replace(".", "").trim();

        if (digits.isEmpty()) {
            return 0;
        }

        return Double.parseDouble(digits);
    }

    // Cập nhật hai ô giá
    private void updatePriceText(float min, float max) {
        edtMinPrice.setText(formatPrice(String.valueOf((int) min)));
        edtMaxPrice.setText(formatPrice(String.valueOf((int) max)));

        edtMinPrice.setSelection(edtMinPrice.length());
        edtMaxPrice.setSelection(edtMaxPrice.length());
    }

    // Theo dõi việc nhập giá
    private void addPriceWatcher(EditText editText) {

        editText.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {

                if (updating) return;

                String oldText = s.toString();

                int cursor = editText.getSelectionStart();
                int digitsBeforeCursor = 0;

                for (int i = 0; i < Math.min(cursor, oldText.length()); i++) {
                    if (Character.isDigit(oldText.charAt(i))) {
                        digitsBeforeCursor++;
                    }
                }

                String newText = formatPrice(oldText);

                if (!oldText.equals(newText)) {

                    updating = true;

                    editText.setText(newText);

                    int newCursor = 0;
                    int digitCount = 0;

                    while (newCursor < newText.length()
                            && digitCount < digitsBeforeCursor) {

                        if (Character.isDigit(newText.charAt(newCursor))) {
                            digitCount++;
                        }

                        newCursor++;
                    }

                    editText.setSelection(
                            Math.min(newCursor, newText.length())
                    );

                    updating = false;
                }

                updateSliderFromInput();
            }
        });
    }

    // Nhập giá thì cập nhật thanh trượt
    private void updateSliderFromInput() {

        if (updating) return;

        String minText = edtMinPrice.getText().toString();
        String maxText = edtMaxPrice.getText().toString();

        if (minText.isEmpty() || maxText.isEmpty()) return;

        try {
            float min = (float) parsePrice(minText);
            float max = (float) parsePrice(maxText);

            if (min >= MIN_VALUE
                    && max <= MAX_VALUE
                    && min <= max) {

                updating = true;
                rangePrice.setValues(min, max);
                updating = false;
            }

        } catch (Exception e) {
            updating = false;
        }
    }

    // Áp dụng bộ lọc
    private void applyFilter() {

        String minText = edtMinPrice.getText().toString().trim();
        String maxText = edtMaxPrice.getText().toString().trim();

        if (minText.isEmpty() || maxText.isEmpty()) {
            edtMinPrice.setError("Vui lòng nhập khoảng giá");
            return;
        }

        double minPrice = parsePrice(minText);
        double maxPrice = parsePrice(maxText);

        if (minPrice < MIN_VALUE
                || maxPrice > MAX_VALUE
                || minPrice > maxPrice) {

            edtMaxPrice.setError("Khoảng giá không hợp lệ");
            return;
        }

        int conditionIndex = 0;
        int checkedId = rgCondition.getCheckedRadioButtonId();

        if (checkedId != -1) {
            conditionIndex = rgCondition.indexOfChild(
                    findViewById(checkedId)
            );
        }

        Intent intent = new Intent();

        intent.putExtra("minPrice", minPrice);
        intent.putExtra("maxPrice", maxPrice);
        intent.putExtra("conditionIndex", conditionIndex);

        setResult(RESULT_OK, intent);
        finish();
    }

    // Đặt lại bộ lọc
    private void resetFilter() {

        updating = true;

        rangePrice.setValues(MIN_VALUE, MAX_VALUE);
        updatePriceText(MIN_VALUE, MAX_VALUE);

        RadioButton firstButton =
                (RadioButton) rgCondition.getChildAt(0);

        firstButton.setChecked(true);

        updating = false;
    }
}
