package com.cdcas.allinone.translate;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cdcas.allinone.R;
import com.cdcas.allinone.chat.ChatActivity;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class TranslateActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "ai_chat_prefs";
    private static final String KEY_API_URL = "api_url";
    private static final String KEY_API_KEY = "api_key";
    private static final String KEY_MODEL = "model";

    private EditText etInput;
    private TextView tvResult;
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private String apiUrl;
    private String apiKey;
    private String model;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_translate);
        initViews();
    }

    private void initViews() {
        ImageView ivBack = findViewById(R.id.iv_back);
        ivBack.setOnClickListener(v -> finish());
        etInput = findViewById(R.id.et_input);
        tvResult = findViewById(R.id.tv_result);
        findViewById(R.id.btn_translate_en).setOnClickListener(v -> translate("英文"));
        findViewById(R.id.btn_translate_zh).setOnClickListener(v -> translate("中文"));
    }

    private boolean loadApiConfig() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        apiUrl = prefs.getString(KEY_API_URL, "");
        apiKey = prefs.getString(KEY_API_KEY, "");
        model = prefs.getString(KEY_MODEL, "glm-4-flash");
        return !apiUrl.isEmpty() && !apiKey.isEmpty();
    }

    private void translate(String targetLang) {
        String text = etInput.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            Toast.makeText(this, "请输入要翻译的内容", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!loadApiConfig()) {
            Toast.makeText(this, "请先在 AI 聊天中配置 API", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, ChatActivity.class));
            return;
        }

        tvResult.setText("翻译中...");

        String prompt = "请将以下文本翻译为" + targetLang + "，只输出翻译结果，不要添加任何解释：\n\n" + text;

        executor.execute(() -> {
            try {
                JsonObject body = new JsonObject();
                body.addProperty("model", model);

                JsonArray messages = new JsonArray();

                JsonObject systemMsg = new JsonObject();
                systemMsg.addProperty("role", "system");
                systemMsg.addProperty("content", "你是一个专业的翻译助手，请准确翻译用户提供的文本，只输出翻译结果。");
                messages.add(systemMsg);

                JsonObject userMsg = new JsonObject();
                userMsg.addProperty("role", "user");
                userMsg.addProperty("content", prompt);
                messages.add(userMsg);

                body.add("messages", messages);

                RequestBody requestBody = RequestBody.create(
                        body.toString(),
                        MediaType.parse("application/json; charset=utf-8")
                );

                Request request = new Request.Builder()
                        .url(apiUrl)
                        .addHeader("Authorization", "Bearer " + apiKey)
                        .addHeader("Content-Type", "application/json")
                        .post(requestBody)
                        .build();

                Response response = client.newCall(request).execute();
                String responseBody = response.body() != null ? response.body().string() : "";

                if (response.isSuccessful()) {
                    JsonObject json = JsonParser.parseString(responseBody).getAsJsonObject();
                    JsonArray choices = json.getAsJsonArray("choices");
                    if (choices != null && choices.size() > 0) {
                        JsonObject firstChoice = choices.get(0).getAsJsonObject();
                        JsonObject message = firstChoice.getAsJsonObject("message");
                        String content = message.get("content").getAsString();
                        handler.post(() -> tvResult.setText(content.trim()));
                    } else {
                        handler.post(() -> tvResult.setText("翻译失败：未收到有效回复"));
                    }
                } else {
                    String errorMsg = "请求失败 (" + response.code() + ")";
                    try {
                        JsonObject errJson = JsonParser.parseString(responseBody).getAsJsonObject();
                        if (errJson.has("error")) {
                            JsonObject error = errJson.getAsJsonObject("error");
                            if (error.has("message")) {
                                errorMsg = error.get("message").getAsString();
                            }
                        }
                    } catch (Exception ignored) {}
                    final String finalError = errorMsg;
                    handler.post(() -> tvResult.setText("翻译失败：" + finalError));
                }
            } catch (IOException e) {
                handler.post(() -> tvResult.setText("网络错误：" + e.getMessage()));
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
