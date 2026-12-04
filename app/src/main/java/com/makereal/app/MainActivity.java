package com.makereal.app;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.arthenica.ffmpegkit.FFmpegKit;
import com.arthenica.ffmpegkit.FFmpegSession;
import com.arthenica.ffmpegkit.ReturnCode;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends AppCompatActivity {
    private static final int PICK_VIDEO_REQUEST = 101;
    private static final int PERMISSION_REQUEST_CODE = 102;
    private Button btnSelect, btnSave;
    private TextView tvStatus;
    private ProgressBar progressBar;
    private File tempInputFile;
    private File processedFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        btnSelect = findViewById(R.id.btnSelect);
        btnSave = findViewById(R.id.btnSave);
        tvStatus = findViewById(R.id.tvStatus);
        progressBar = findViewById(R.id.progressBar);
        btnSave.setEnabled(false);
        btnSave.setAlpha(0.5f);
        
        btnSelect.setOnClickListener(v -> {
            if (checkPermissions()) openVideoPicker();
            else requestPermissions();
        });
        btnSave.setOnClickListener(v -> saveToDownloads());
    }
    
    private boolean checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
    }
    
    private void requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_MEDIA_VIDEO}, PERMISSION_REQUEST_CODE);
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISSION_REQUEST_CODE);
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openVideoPicker();
        } else {
            Toast.makeText(this, "Permission required", Toast.LENGTH_LONG).show();
        }
    }
    
    private void openVideoPicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_VIDEO_REQUEST);
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_VIDEO_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            processVideo(data.getData());
        }
    }
    
    private void processVideo(Uri videoUri) {
        btnSelect.setEnabled(false);
        btnSave.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText("🎬 Copying video...");
        
        new Thread(() -> {
            try {
                tempInputFile = new File(getCacheDir(), "input_" + System.currentTimeMillis() + ".mp4");
                try (InputStream in = getContentResolver().openInputStream(videoUri);
                     OutputStream out = new FileOutputStream(tempInputFile)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) != -1) out.write(buf, 0, len);
                }
                
                runOnUiThread(() -> tvStatus.setText("🎨 Applying Cinematic Realism Engine..."));
                processedFile = new File(getCacheDir(), "processed_" + System.currentTimeMillis() + ".mp4");
                
                // 🎬 ADVANCED CINEMATIC FILTER PIPELINE
                // 1. noise=alls=20:allf=t+u -> Realistic camera sensor film grain (breaks AI smoothness)
                // 2. eq=contrast=1.12:brightness=-0.02:saturation=1.08 -> Cinematic color grading
                // 3. unsharp=5:5:0.8:3:3:0.4 -> Sharpen details AI smoothing destroyed
                // 4. vignette=PI/4 -> Subtle lens vignette (mimics real camera optics)
                // 5. curves=preset=cross_process -> Professional color curve
                // 6. -preset ultrafast -tune fastdecode -> Maximum speed on low-end phones
                // 7. -crf 23 -> High quality encoding
                // 8. -threads 0 -> Use all CPU cores
                // 9. -c:a copy -> Skip audio re-encoding (huge speed boost)
                String cmd = "-hide_banner -y -i \"" + tempInputFile.getAbsolutePath() + "\" " +
                             "-vf \"noise=alls=20:allf=t+u,eq=contrast=1.12:brightness=-0.02:saturation=1.08,unsharp=5:5:0.8:3:3:0.4,vignette=PI/4,curves=preset=cross_process\" " +
                             "-c:v libx264 -preset ultrafast -tune fastdecode -crf 23 -threads 0 " +
                             "-c:a copy -movflags +faststart \"" + 
                             processedFile.getAbsolutePath() + "\"";
                             
                FFmpegSession session = FFmpegKit.execute(cmd);
                
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    if (ReturnCode.isSuccess(session.getReturnCode())) {
                        tvStatus.setText("✅ Video is now CINEMATIC REAL!\nReady to save.");
                        btnSave.setEnabled(true);
                        btnSave.setAlpha(1.0f);
                    } else {
                        tvStatus.setText("❌ Processing failed. Try another video.");
                        btnSelect.setEnabled(true);
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setText("❌ Error: " + e.getMessage());
                    btnSelect.setEnabled(true);
                });
            }
        }).start();
    }
    
    private void saveToDownloads() {
        if (processedFile == null || !processedFile.exists()) return;
        try {
            String fileName = "MakeReal_" + System.currentTimeMillis() + ".mp4";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Video.Media.DISPLAY_NAME, fileName);
                values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
                values.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    try (OutputStream out = getContentResolver().openOutputStream(uri);
                         FileInputStream in = new FileInputStream(processedFile)) {
                        byte[] buf = new byte[8192];
                        int len;
                        while ((len = in.read(buf)) != -1) out.write(buf, 0, len);
                    }
                }
            } else {
                File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (!downloadsDir.exists()) downloadsDir.mkdirs();
                File destFile = new File(downloadsDir, fileName);
                try (FileInputStream in = new FileInputStream(processedFile);
                     FileOutputStream out = new FileOutputStream(destFile)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) != -1) out.write(buf, 0, len);
                }
            }
            Toast.makeText(this, "✅ Saved to Downloads!", Toast.LENGTH_LONG).show();
            tvStatus.setText("✅ Saved! Process another video.");
            btnSelect.setEnabled(true);
            btnSave.setEnabled(false);
            btnSave.setAlpha(0.5f);
            if (tempInputFile != null) tempInputFile.delete();
            if (processedFile != null) processedFile.delete();
        } catch (Exception e) {
            Toast.makeText(this, "❌ Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
