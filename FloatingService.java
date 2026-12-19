package com.rizz999.floatingai;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FloatingService extends Service {

    // Change this if Google retires the model name
    static final String MODEL = "gemini-2.5-flash";

    WindowManager wm;
    TextView bubble;
    LinearLayout panel;
    TextView output;
    EditText input;
    WindowManager.LayoutParams bubbleLp, panelLp;
    boolean panelShown = false;

    final Handler ui = new Handler(Looper.getMainLooper());
    final ExecutorService io = Executors.newSingleThreadExecutor();

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        startAsForeground();
        buildBubble();
        buildPanel();
    }

    private void startAsForeground() {
        NotificationChannel ch = new NotificationChannel("float", "Floating AI",
                NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "float")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("RIZZ999 Floating AI is running")
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void buildBubble() {
        bubble = new TextView(this);
        bubble.setText("♑");
        bubble.setTextSize(24);
        bubble.setTextColor(0xFFFFFFFF);
        bubble.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xFF7B2FF7);
        bg.setStroke(dp(2), 0xFFE0AAFF);
        bubble.setBackground(bg);

        bubbleLp = new WindowManager.LayoutParams(dp(56), dp(56),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        bubbleLp.gravity = Gravity.TOP | Gravity.START;
        bubbleLp.x = dp(16);
        bubbleLp.y = dp(200);

        drag(bubble, bubbleLp, bubble, this::togglePanel);
        wm.addView(bubble, bubbleLp);
    }

    private void buildPanel() {
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF2120022);
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(2), 0xFF9D4EDD);
        panel.setBackground(bg);

        // Draggable header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("♑ RIZZ999 AI");
        title.setTextColor(0xFFE0AAFF);
        title.setTextSize(16);
        title.setPadding(0, dp(4), 0, dp(8));
        TextView close = new TextView(this);
        close.setText("✕");
        close.setTextColor(0xFFE0AAFF);
        close.setTextSize(18);
        close.setPadding(dp(12), dp(4), dp(4), dp(8));
        close.setOnClickListener(v -> togglePanel());
        header.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(close);

        output = new TextView(this);
        output.setTextColor(0xFFFFFFFF);
        output.setTextSize(14);
        output.setText("Ask anything, or paste text and press Translate.");
        output.setTextIsSelectable(true);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(output);

        input = new EditText(this);
        input.setHint("Type here…");
        input.setHintTextColor(0xFF8A6FB0);
        input.setTextColor(0xFFFFFFFF);
        input.setBackgroundColor(0x33FFFFFF);
        input.setMaxLines(4);
        input.setPadding(dp(10), dp(8), dp(10), dp(8));

        LinearLayout row = new LinearLayout(this);
        Button chat = btn("Chat");
        Button tr = btn("Translate ID");
        chat.setOnClickListener(v -> ask(input.getText().toString().trim(), false));
        tr.setOnClickListener(v -> ask(input.getText().toString().trim(), true));
        row.addView(chat, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tr, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        panel.addView(header);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(220)));
        panel.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        panel.addView(row);

        int w = getResources().getDisplayMetrics().widthPixels - dp(32);
        panelLp = new WindowManager.LayoutParams(w, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        panelLp.gravity = Gravity.TOP | Gravity.START;
        panelLp.x = dp(16);
        panelLp.y = dp(80);
        panelLp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN;

        drag(header, panelLp, panel, null);
    }

    private Button btn(String t) {
        Button b = new Button(this);
        b.setText(t);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundColor(0xFF7B2FF7);
        return b;
    }

    private void togglePanel() {
        if (panelShown) {
            wm.removeView(panel);
        } else {
            wm.addView(panel, panelLp);
        }
        panelShown = !panelShown;
    }

    private void drag(View handle, WindowManager.LayoutParams lp, View target, Runnable tap) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            int sx, sy;
            float tx, ty;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getAction();
                if (a == MotionEvent.ACTION_DOWN) {
                    sx = lp.x;
                    sy = lp.y;
                    tx = e.getRawX();
                    ty = e.getRawY();
                    moved = false;
                    return true;
                } else if (a == MotionEvent.ACTION_MOVE) {
                    int dx = (int) (e.getRawX() - tx);
                    int dy = (int) (e.getRawY() - ty);
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved = true;
                    if (moved) {
                        lp.x = sx + dx;
                        lp.y = sy + dy;
                        wm.updateViewLayout(target, lp);
                    }
                    return true;
                } else if (a == MotionEvent.ACTION_UP) {
                    if (!moved && tap != null) tap.run();
                    return true;
                }
                return false;
            }
        });
    }

    private void ask(String text, boolean translate) {
        if (text.isEmpty()) return;
        String key = getSharedPreferences("cfg", MODE_PRIVATE).getString("key", "");
        if (key.isEmpty()) {
            output.setText("Open the app and save your Gemini API key first.");
            return;
        }
        String prompt = translate
                ? "Translate the following text to Indonesian. Reply with the translation only:\n\n" + text
                : text;
        output.setText("Thinking…");
        io.execute(() -> {
            String result;
            try {
                result = callGemini(key, prompt);
            } catch (Exception ex) {
                result = "Error: " + ex.getMessage();
            }
            String finalResult = result;
            ui.post(() -> output.setText(finalResult));
        });
    }

    private String callGemini(String key, String prompt) throws Exception {
        URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/"
                + MODEL + ":generateContent");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("x-goog-api-key", key);
        c.setConnectTimeout(15000);
        c.setReadTimeout(60000);
        c.setDoOutput(true);

        JSONObject body = new JSONObject().put("contents", new JSONArray().put(
                new JSONObject().put("parts", new JSONArray().put(
                        new JSONObject().put("text", prompt)))));
        try (OutputStream os = c.getOutputStream()) {
            os.write(body.toString().getBytes("UTF-8"));
        }

        int code = c.getResponseCode();
        InputStream is = code < 400 ? c.getInputStream() : c.getErrorStream();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        String resp = bos.toString("UTF-8");

        JSONObject json = new JSONObject(resp);
        if (code >= 400) {
            return "Error " + code + ": "
                    + json.optJSONObject("error").optString("message", resp);
        }
        return json.getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts")
                .getJSONObject(0).getString("text");
    }

    @Override
    public void onDestroy() {
        try { wm.removeView(bubble); } catch (Exception ignored) {}
        if (panelShown) {
            try { wm.removeView(panel); } catch (Exception ignored) {}
        }
        io.shutdownNow();
        super.onDestroy();
    }
}
