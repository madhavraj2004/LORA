package com.lora.disaster;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class ModelDownloadActivity extends AppCompatActivity {

    private Button      btnDownload;
    private ProgressBar progressBar;
    private TextView    statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_model_download);

        btnDownload  = findViewById(R.id.btnDownload);
        progressBar  = findViewById(R.id.progressBar);
        statusText   = findViewById(R.id.statusText);

        // If model already downloaded skip straight to main app
        if (ModelDownloadManager.isModelReady(this)) {
            goToMainApp();
            return;
        }

        statusText.setText("AI model not downloaded yet (~2.2 GB needed)");

        btnDownload.setOnClickListener(v -> startDownload());
    }

    private void startDownload() {
        btnDownload.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        statusText.setText("Connecting to server...");

        ModelDownloadManager.downloadModel(
                this,
                percent -> progressBar.setProgress(percent),
                text    -> statusText.setText(text),
                () -> {
                    progressBar.setProgress(100);
                    statusText.setText("Download complete! Starting app...");
                    new Handler().postDelayed(this::goToMainApp, 1500);
                },
                error -> {
                    btnDownload.setEnabled(true);
                    progressBar.setVisibility(View.GONE);
                    statusText.setText(error);
                }
        );
    }
    private void goToMainApp() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}