package com.lora.disaster;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class ModelDownloadManager {

    private static final String MODEL_URL =
            "https://huggingface.co/rajmadhav/phi3-disaster/resolve/main/phi3-mini-q4.gguf";

    private static final String MODEL_FILENAME = "phi3-mini-q4.gguf";
    private static final long   MIN_VALID_SIZE = 2_000_000_000L; // 2 GB

    public static File getModelFile(Context ctx) {
        return new File(ctx.getFilesDir(), MODEL_FILENAME);
    }

    public static boolean isModelReady(Context ctx) {
        File f = getModelFile(ctx);
        return f.exists() && f.length() >= MIN_VALID_SIZE;
    }

    public static void downloadModel(Context ctx,
                                     Consumer<Integer> onProgress,
                                     Consumer<String>  onProgressText,
                                     Runnable          onDone,
                                     Consumer<String>  onError) {

        Handler main    = new Handler(Looper.getMainLooper());
        File    outFile = getModelFile(ctx);

        new Thread(() -> {
            try {
                OkHttpClient client = new OkHttpClient.Builder()
                        .followRedirects(true)
                        .followSslRedirects(true)
                        .connectTimeout(30, TimeUnit.SECONDS)
                        .readTimeout(600, TimeUnit.SECONDS)
                        .build();

                Request request = new Request.Builder()
                        .url(MODEL_URL)
                        .header("User-Agent", "Mozilla/5.0")
                        .build();

                main.post(() -> onProgressText.accept("Connecting to server..."));

                Response     response = client.newCall(request).execute();
                ResponseBody body     = response.body();

                if (!response.isSuccessful() || body == null) {
                    main.post(() -> onError.accept(
                            "Server error: " + response.code() +
                                    "\nCheck internet connection and try again."));
                    return;
                }

                long totalBytes = body.contentLength();
                main.post(() -> onProgressText.accept("Starting download..."));

                // Stream directly to file
                InputStream      in  = body.byteStream();
                FileOutputStream out = new FileOutputStream(outFile);

                byte[] buf     = new byte[131072]; // 128 KB chunks
                long written   = 0;
                int  lastPct   = -1;
                int  read;

                while ((read = in.read(buf)) != -1) {
                    out.write(buf, 0, read);
                    written += read;

                    // Update progress
                    int pct = totalBytes > 0
                            ? (int)(written * 100L / totalBytes)
                            : (int)((written / (1024 * 1024)) % 99);

                    if (pct != lastPct) {
                        lastPct = pct;
                        final long mb      = written / (1024 * 1024);
                        final long totalMb = totalBytes / (1024 * 1024);
                        final int  fpct    = pct;

                        main.post(() -> {
                            onProgress.accept(fpct);
                            if (totalBytes > 0) {
                                onProgressText.accept(
                                        "Downloading... " + mb + " / " + totalMb + " MB  (" + fpct + "%)");
                            } else {
                                onProgressText.accept("Downloaded " + mb + " MB...");
                            }
                        });
                    }
                }

                out.flush();
                out.close();
                in.close();
                response.close();

                // Verify file size
                if (outFile.length() < MIN_VALID_SIZE) {
                    long gotMb = outFile.length() / (1024 * 1024);
                    outFile.delete();
                    main.post(() -> onError.accept(
                            "Download incomplete: got " + gotMb + " MB, expected ~2200 MB.\n" +
                                    "Tap Download to retry."));
                    return;
                }

                main.post(onDone);

            } catch (IOException e) {
                if (outFile.exists() && outFile.length() < MIN_VALID_SIZE) {
                    outFile.delete();
                }
                main.post(() -> onError.accept(
                        "Download failed: " + e.getMessage() +
                                "\nCheck your internet connection and try again."));
            }
        }).start();
    }
}