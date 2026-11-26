
package com.example.studentmarketandroid;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

public class ChooseImagesActivity extends AppCompatActivity {

    private GridLayout gridImages;
    private TextView btnDonePicker;

    private final ArrayList<Uri> imageList = new ArrayList<>();
    private final Set<String> selectedImages = new LinkedHashSet<>();

    private static final int MAX_IMAGES = 5;

    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_choose_images);

        gridImages = findViewById(R.id.gridImages);
        btnDonePicker = findViewById(R.id.btnDonePicker);

        permissionLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.RequestMultiplePermissions(),
                        result -> {
                            if (hasImagePermission()) {
                                loadImages();
                            } else {
                                Toast.makeText(
                                        this,
                                        "Bạn cần cấp quyền truy cập ảnh",
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        }
                );

        findViewById(R.id.btnClosePicker).setOnClickListener(v -> finish());

        btnDonePicker.setOnClickListener(v -> returnSelectedImages());

        findViewById(R.id.btnUseSelectedImages)
                .setOnClickListener(v -> returnSelectedImages());

        checkPermissionAndLoad();
    }

    // KIỂM TRA QUYỀN TRUY CẬP ẢNH
    private void checkPermissionAndLoad() {

        if (hasImagePermission()) {
            loadImages();
        } else {
            requestImagePermission();
        }
    }

    private boolean hasImagePermission() {

        if (Build.VERSION.SDK_INT >= 34) {
            return ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
                    || ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ) == PackageManager.PERMISSION_GRANTED;
        }

        if (Build.VERSION.SDK_INT >= 33) {
            return ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED;
        }

        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestImagePermission() {

        if (Build.VERSION.SDK_INT >= 34) {

            permissionLauncher.launch(new String[]{
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            });

        } else if (Build.VERSION.SDK_INT >= 33) {

            permissionLauncher.launch(new String[]{
                    Manifest.permission.READ_MEDIA_IMAGES
            });

        } else {

            permissionLauncher.launch(new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE
            });
        }
    }

    // ĐỌC ẢNH TRONG ĐIỆN THOẠI
    private void loadImages() {

        imageList.clear();

        String[] projection = {
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATE_ADDED
        };

        String sortOrder =
                MediaStore.Images.Media.DATE_ADDED + " DESC";

        try (Cursor cursor = getContentResolver().query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
        )) {

            if (cursor != null) {

                int idColumn = cursor.getColumnIndexOrThrow(
                        MediaStore.Images.Media._ID
                );

                while (cursor.moveToNext()) {

                    long imageId = cursor.getLong(idColumn);

                    Uri imageUri = Uri.withAppendedPath(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            String.valueOf(imageId)
                    );

                    imageList.add(imageUri);
                }
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Không thể tải danh sách ảnh",
                    Toast.LENGTH_SHORT
            ).show();
        }

        displayImages();
    }

    // HIỂN THỊ ẢNH DẠNG LƯỚI
    private void displayImages() {

        gridImages.removeAllViews();
        gridImages.setColumnCount(3);

        int screenWidth = getResources()
                .getDisplayMetrics().widthPixels;

        int itemWidth = (screenWidth - dpToPx(36)) / 3;
        int itemHeight = dpToPx(115);

        for (Uri uri : imageList) {

            FrameLayout frame = new FrameLayout(this);

            GridLayout.LayoutParams params =
                    new GridLayout.LayoutParams();

            params.width = itemWidth;
            params.height = itemHeight;
            params.setMargins(
                    dpToPx(3),
                    dpToPx(3),
                    dpToPx(3),
                    dpToPx(3)
            );

            frame.setLayoutParams(params);

            ImageView imageView = new ImageView(this);

            FrameLayout.LayoutParams imageParams =
                    new FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                    );

            imageView.setLayoutParams(imageParams);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setImageURI(uri);

            frame.addView(imageView);

            TextView checkView = new TextView(this);

            FrameLayout.LayoutParams checkParams =
                    new FrameLayout.LayoutParams(
                            dpToPx(28),
                            dpToPx(28),
                            Gravity.TOP | Gravity.END
                    );

            checkParams.setMargins(
                    0,
                    dpToPx(5),
                    dpToPx(5),
                    0
            );

            checkView.setLayoutParams(checkParams);
            checkView.setGravity(Gravity.CENTER);
            checkView.setTextSize(14);
            checkView.setTextColor(
                    ContextCompat.getColor(this, android.R.color.white)
            );

            frame.addView(checkView);

            updateImageSelection(
                    uri,
                    frame,
                    checkView
            );

            frame.setOnClickListener(v -> {

                String imageUri = uri.toString();

                if (selectedImages.contains(imageUri)) {

                    selectedImages.remove(imageUri);

                } else {

                    if (selectedImages.size() >= MAX_IMAGES) {

                        Toast.makeText(
                                this,
                                "Bạn chỉ được chọn tối đa 5 ảnh",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    selectedImages.add(imageUri);
                }

                updateImageSelection(
                        uri,
                        frame,
                        checkView
                );

                updateSelectedCount();
            });

            gridImages.addView(frame);
        }

        updateSelectedCount();
    }

    // CẬP NHẬT GIAO DIỆN ẢNH ĐƯỢC CHỌN
    private void updateImageSelection(
            Uri uri,
            FrameLayout frame,
            TextView checkView) {

        boolean isSelected =
                selectedImages.contains(uri.toString());

        if (isSelected) {

            frame.setBackgroundColor(
                    ContextCompat.getColor(
                            this,
                            android.R.color.holo_blue_light
                    )
            );

            checkView.setText("✓");
            checkView.setBackgroundColor(
                    ContextCompat.getColor(
                            this,
                            android.R.color.holo_blue_dark
                    )
            );

        } else {

            frame.setBackgroundColor(
                    ContextCompat.getColor(
                            this,
                            android.R.color.transparent
                    )
            );

            checkView.setText("○");
            checkView.setBackgroundColor(
                    ContextCompat.getColor(
                            this,
                            android.R.color.darker_gray
                    )
            );
        }
    }

    // CẬP NHẬT SỐ LƯỢNG ẢNH
    private void updateSelectedCount() {

        btnDonePicker.setText(
                "Xong (" + selectedImages.size() + ")"
        );
    }

    // TRẢ ẢNH ĐÃ CHỌN VỀ MÀN HÌNH ĐĂNG BÁN
    private void returnSelectedImages() {

        if (selectedImages.isEmpty()) {

            Toast.makeText(
                    this,
                    "Vui lòng chọn ít nhất một ảnh",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        ArrayList<String> resultImages =
                new ArrayList<>(selectedImages);

        Intent intent = new Intent();

        intent.putStringArrayListExtra(
                "selectedImages",
                resultImages
        );

        setResult(RESULT_OK, intent);
        finish();
    }

    private int dpToPx(int dp) {

        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }
}
