package com.webscan.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.LinearLayout;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    private static final String BACKEND = "http://127.0.0.1:5000";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        final EditText input = new EditText(this);
        input.setHint("https://example.com");
        root.addView(input);

        final Button btn = new Button(this);
        btn.setText("Scan");
        root.addView(btn);

        final TextView out = new TextView(this);
        out.setText("جاهز. اضغط Scan.");
        ScrollView sc = new ScrollView(this);
        sc.addView(out);
        root.addView(sc);

        setContentView(root);

        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String url = input.getText().toString().trim();
                if (url.isEmpty()) {
                    out.setText("اكتب رابط أولاً");
                    return;
                }
                out.setText("جارٍ الفحص...");
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            URL u = new URL(BACKEND + "/api/scan");
                            HttpURLConnection c = (HttpURLConnection) u.openConnection();
                            c.setRequestMethod("POST");
                            c.setDoOutput(true);
                            c.setRequestProperty("Content-Type", "application/json");
                            String body = "{\"url\":\"" + url + "\"}";
                            OutputStream os = c.getOutputStream();
                            os.write(body.getBytes("UTF-8"));
                            os.close();

                            BufferedReader br = new BufferedReader(
                                    new InputStreamReader(c.getInputStream()));
                            StringBuilder sb = new StringBuilder();
                            String line;
                            while ((line = br.readLine()) != null) sb.append(line);
                            br.close();
                            final String result = sb.toString();

                            new Handler(Looper.getMainLooper()).post(new Runnable() {
                                @Override
                                public void run() {
                                    out.setText(result);
                                }
                            });
                        } catch (final Exception e) {
                            new Handler(Looper.getMainLooper()).post(new Runnable() {
                                @Override
                                public void run() {
                                    out.setText("خطأ: " + e.getMessage());
                                }
                            });
                        }
                    }
                }).start();
            }
        });
    }
}
