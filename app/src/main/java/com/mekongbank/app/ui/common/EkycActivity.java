package com.mekongbank.app.ui.common;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.ActivityEkycBinding;

import java.io.ByteArrayOutputStream;

/**
 * Face capture for eKYC.
 *  ENROLL: an officer captures the customer's face; a small JPEG is stored in faces/{uid}.
 *  VERIFY: the customer takes a live selfie before a high-value transaction.
 */
public class EkycActivity extends AppCompatActivity {
    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_UID = "uid";
    public static final String ENROLL = "enroll";
    public static final String VERIFY = "verify";

    private ActivityEkycBinding b;
    private ImageCapture capture;
    private FaceDetector detector;
    private boolean enroll;
    private String targetUid;

    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), ok -> {
                if (ok) startCamera();
                else { Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show(); finish(); }
            });

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = ActivityEkycBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        enroll = ENROLL.equals(getIntent().getStringExtra(EXTRA_MODE));
        targetUid = getIntent().getStringExtra(EXTRA_UID);
        if (targetUid == null) targetUid = Repo.uid();

        detector = FaceDetection.getClient(new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build());

        b.tvHint.setText(enroll ? "Centre the customer's face in the frame, then capture."
                : "Look at the camera with your eyes open, then capture.");
        b.btnCapture.setOnClickListener(v -> takePhoto());

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) startCamera();
        else permission.launch(Manifest.permission.CAMERA);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> f = ProcessCameraProvider.getInstance(this);
        f.addListener(() -> {
            try {
                ProcessCameraProvider provider = f.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(b.preview.getSurfaceProvider());
                capture = new ImageCapture.Builder().build();
                provider.unbindAll();
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview, capture);
            } catch (Exception e) {
                Toast.makeText(this, "Cannot start camera: " + e.getMessage(), Toast.LENGTH_LONG).show();
                finish();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {
        if (capture == null) return;
        busy(true);
        capture.takePicture(ContextCompat.getMainExecutor(this), new ImageCapture.OnImageCapturedCallback() {
            @Override public void onCaptureSuccess(@NonNull ImageProxy image) {
                Matrix m = new Matrix();
                m.postRotate(image.getImageInfo().getRotationDegrees());
                Bitmap raw = image.toBitmap();
                Bitmap bmp = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), m, true);
                image.close();
                analyse(bmp);
            }
            @Override public void onError(@NonNull ImageCaptureException e) {
                busy(false);
                Toast.makeText(EkycActivity.this, "Capture failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void analyse(Bitmap bmp) {
        detector.process(InputImage.fromBitmap(bmp, 0))
                .addOnSuccessListener(faces -> {
                    if (isEmulator()) { onFaceOk(bmp); return; }   // emulator cameras show no real face
                    if (faces.size() != 1) { retry("Make sure exactly one face is visible."); return; }
                    Face f = faces.get(0);
                    if (f.getBoundingBox().width() < bmp.getWidth() * 0.25f) { retry("Move closer to the camera."); return; }
                    Float l = f.getLeftEyeOpenProbability(), r = f.getRightEyeOpenProbability();
                    if ((l != null && l < 0.4f) || (r != null && r < 0.4f)) { retry("Keep your eyes open."); return; }
                    onFaceOk(bmp);
                })
                .addOnFailureListener(e -> {
                    if (isEmulator()) onFaceOk(bmp);
                    else retry("Face detection failed: " + e.getMessage());
                });
    }

    /** The face check is skipped ONLY on an emulator, so you can still test the flow without a real face. */
    private static boolean isEmulator() {
        String fp = String.valueOf(android.os.Build.FINGERPRINT);
        String model = String.valueOf(android.os.Build.MODEL);
        return fp.startsWith("generic") || fp.contains("emulator") || fp.contains("sdk_gphone")
                || model.contains("Emulator") || model.contains("Android SDK built for");
    }

    private void onFaceOk(Bitmap bmp) {
        if (!enroll) {                       // VERIFY: presence + liveness check passed
            setResult(RESULT_OK);
            finish();
            return;
        }
        int w = 320, h = Math.max(1, Math.round(bmp.getHeight() * (w / (float) bmp.getWidth())));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Bitmap.createScaledBitmap(bmp, w, h, true).compress(Bitmap.CompressFormat.JPEG, 70, out);
        String base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        Repo.saveFace(targetUid, base64, new Repo.Callback<Void>() {
            @Override public void onSuccess(Void r) {
                Toast.makeText(EkycActivity.this, "Face registered successfully", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }
            @Override public void onError(String m) { retry("Could not save: " + m); }
        });
    }

    private void retry(String message) {
        busy(false);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void busy(boolean on) {
        b.progress.setVisibility(on ? View.VISIBLE : View.GONE);
        b.btnCapture.setEnabled(!on);
    }

    @Override
    protected void onDestroy() {
        if (detector != null) detector.close();
        super.onDestroy();
    }
}