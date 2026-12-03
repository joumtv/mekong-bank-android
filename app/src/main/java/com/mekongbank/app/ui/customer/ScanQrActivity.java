package com.mekongbank.app.ui.customer;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.journeyapps.barcodescanner.BarcodeCallback;
import com.journeyapps.barcodescanner.BarcodeResult;

import com.mekongbank.app.databinding.ActivityScanQrBinding;
import com.mekongbank.app.databinding.DialogMyQrBinding;
import com.mekongbank.app.util.QrUtil;
import com.mekongbank.app.util.Session;

import java.util.Locale;

public class ScanQrActivity extends AppCompatActivity {
    private ActivityScanQrBinding b;
    private boolean flashOn = false;

    private final ActivityResultLauncher<String> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    try {
                        Bitmap bitmap;
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                            android.graphics.ImageDecoder.Source source = android.graphics.ImageDecoder.createSource(getContentResolver(), uri);
                            bitmap = android.graphics.ImageDecoder.decodeBitmap(source, (decoder, info, src) -> {
                                decoder.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                            });
                        } else {
                            bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
                        }
                        String decodedText = QrUtil.decodeQrBitmap(bitmap);

                        if (decodedText != null && !decodedText.isEmpty()) {
                            handleScannedResult(decodedText);
                        } else {
                            Toast.makeText(this, "No QR code found in selected photo", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Could not decode QR code from selected photo", Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityScanQrBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.btnBack.setOnClickListener(v -> finish());
        b.btnGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        b.btnFlash.setOnClickListener(v -> {
            flashOn = !flashOn;
            if (flashOn) b.barcodeScanner.setTorchOn();
            else b.barcodeScanner.setTorchOff();
        });

        b.btnMyQr.setOnClickListener(v -> showMyQrDialog());

        b.zoomSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                // Adjust scanner zoom if supported
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        b.barcodeScanner.decodeContinuous(new BarcodeCallback() {
            @Override
            public void barcodeResult(BarcodeResult result) {
                if (result.getText() != null) {
                    b.barcodeScanner.pause();
                    handleScannedResult(result.getText());
                }
            }
        });
    }

    private void handleScannedResult(String text) {
        String acc = QrUtil.parseAccount(text);
        if (acc != null && !acc.isEmpty()) {
            startActivity(new Intent(this, TransferActivity.class)
                    .putExtra(TransferActivity.EXTRA_ACCOUNT, acc));
            finish();
        } else {
            Toast.makeText(this, "Scanned: " + text, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void showMyQrDialog() {
        DialogMyQrBinding sb = DialogMyQrBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(sb.getRoot());

        String name = Session.user == null ? "MEKONG BANK USER" : Session.user.fullName.toUpperCase(Locale.ROOT);
        String accNum = Session.primaryAccountId != null && !Session.primaryAccountId.isEmpty() ? Session.primaryAccountId : "3920685817";

        sb.tvHolderName.setText(name);
        sb.tvAccountNumber.setText("Account: " + accNum);
        sb.tvBranchName.setText("MekongBank - Chi nhánh TP.HCM - Hội Sở");

        Bitmap qrBmp = QrUtil.generateQr(QrUtil.encodePayload(accNum, name), 500);
        if (qrBmp != null) {
            sb.ivQrCode.setImageBitmap(qrBmp);
        }

        sb.btnCopyAcc.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Account Number", accNum));
                Toast.makeText(this, "Account number copied", Toast.LENGTH_SHORT).show();
            }
        });

        sb.btnDownload.setOnClickListener(v -> {
            Bitmap cardBmp = QrUtil.captureView(sb.cardQr);
            if (cardBmp != null) {
                try {
                    MediaStore.Images.Media.insertImage(
                            getContentResolver(),
                            cardBmp,
                            "MekongBank_VietQR_" + accNum,
                            "Mekong Bank Account VietQR Card"
                    );
                    Toast.makeText(this, "Full VietQR card saved to gallery!", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Failed to save VietQR card", Toast.LENGTH_SHORT).show();
                }
            }
        });

        sb.btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        b.barcodeScanner.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        b.barcodeScanner.pause();
    }
}
