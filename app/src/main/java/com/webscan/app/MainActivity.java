package com.webscan.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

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

        final Button scanBtn = new Button(this);
        scanBtn.setText("SCAN");
        root.addView(scanBtn);

        final Button deployBtn = new Button(this);
        deployBtn.setText("Deploy Shell");
        deployBtn.setVisibility(View.GONE);
        root.addView(deployBtn);

        final TextView out = new TextView(this);
        out.setText("جاهز. اضغط Scan.");
        ScrollView sc = new ScrollView(this);
        sc.addView(out);
        root.addView(sc);

        setContentView(root);

        scanBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String url = input.getText().toString().trim();
                if (url.isEmpty()) { out.setText("اكتب رابط أولاً"); return; }
                out.setText("جارٍ الفحص...");
                deployBtn.setVisibility(View.GONE);

                new Thread(new Runnable() {
                    @Override public void run() {
                        final String result = postJson(BACKEND + "/api/scan", "{\"url\":\"" + url + "\"}");
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                try {
                                    JSONObject j = new JSONObject(result);
                                    if (j.has("error")) {
                                        out.setText(j.getString("error"));
                                        return;
                                    }
                                    out.setText(formatReport(result));
                                    JSONObject res = j.optJSONObject("results");
                                    if (res != null) {
                                        String wpscan = res.optString("wpscan", "");
                                        String subscan = res.optString("sub_scan", "");
                                        if (wpscan.contains("can_deploy") || subscan.contains("can_deploy")) {
                                            deployBtn.setVisibility(View.VISIBLE);
                                        }
                                    }
                                } catch (Exception e) {
                                    out.setText(result);
                                }
                            }
                        });
                    }
                }).start();
            }
        });

        deployBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String url = input.getText().toString().trim();
                if (url.isEmpty()) { out.setText("اكتب رابط أولاً"); return; }
                out.setText("جارٍ رفع الشل...");

                new Thread(new Runnable() {
                    @Override public void run() {
                        final String result = postJson(BACKEND + "/api/deploy", "{\"url\":\"" + url + "\"}");
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                out.setText(result);
                            }
                        });
                    }
                }).start();
            }
        });
    }

    private String formatReport(String json) {
        try {
            JSONObject j = new JSONObject(json);
            JSONObject res = j.optJSONObject("results");
            if (res == null) return json;
            StringBuilder sb = new StringBuilder();
            sb.append("URL: ").append(j.optString("url", "")).append("\n\n");
            String[] keys = {"wpscan", "subdomains", "sub_scan", "nmap", "whatweb", "dirscan", "nikto"};
            for (String k : keys) {
                String v = res.optString(k, "");
                if (v.isEmpty()) continue;
                sb.append("=== ").append(k.toUpperCase()).append(" ===\n");
                sb.append(v).append("\n\n");
            }
            return sb.toString();
        } catch (Exception e) {
            return json;
        }
    }

    private String postJson(String url, String body) {
        try {
            URL u = new URL(url);
            HttpURLConnection c = (HttpURLConnection) u.openConnection();
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            OutputStream os = c.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();

            BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return sb.toString();
        } catch (Exception e) {
            return "خطأ: " + e.getMessage();
        }
    }
}
