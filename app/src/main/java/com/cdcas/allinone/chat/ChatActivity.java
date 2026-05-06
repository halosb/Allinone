package com.cdcas.allinone.chat;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cdcas.allinone.R;
import com.cdcas.allinone.db.DatabaseHelper;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ChatActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "ai_chat_prefs";
    private static final String KEY_API_URL = "api_url";
    private static final String KEY_API_KEY = "api_key";
    private static final String KEY_MODEL = "model";

    private RecyclerView rvChat;
    private EditText etMessage;
    private ImageView ivSend, ivSettings, ivNewChat, ivHistory;
    private TextView tvTitle;
    private LinearLayout layoutApiSetup;
    private EditText etApiUrl, etApiKey, etModel;
    private MaterialButton btnSaveApi;

    private ChatAdapter adapter;
    private final List<JsonObject> conversationHistory = new ArrayList<>();
    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .build();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private DatabaseHelper dbHelper;
    private String apiUrl;
    private String apiKey;
    private String model;

    // 当前会话
    private long currentConversationId = -1;
    private boolean isNewConversation = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        dbHelper = DatabaseHelper.getInstance(this);
        initViews();
        loadApiConfig();
    }

    private void initViews() {
        rvChat = findViewById(R.id.rv_chat);
        etMessage = findViewById(R.id.et_message);
        ivSend = findViewById(R.id.iv_send);
        ivSettings = findViewById(R.id.iv_settings);
        ivNewChat = findViewById(R.id.iv_new_chat);
        ivHistory = findViewById(R.id.iv_history);
        tvTitle = findViewById(R.id.tv_title);
        layoutApiSetup = findViewById(R.id.layout_api_setup);
        etApiUrl = findViewById(R.id.et_api_url);
        etApiKey = findViewById(R.id.et_api_key);
        etModel = findViewById(R.id.et_model);
        btnSaveApi = findViewById(R.id.btn_save_api);

        adapter = new ChatAdapter();
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        rvChat.setAdapter(adapter);

        findViewById(R.id.iv_back).setOnClickListener(v -> finish());
        ivSend.setOnClickListener(v -> sendMessage());
        ivSettings.setOnClickListener(v -> showApiSetup());
        btnSaveApi.setOnClickListener(v -> saveApiConfig());
        ivNewChat.setOnClickListener(v -> startNewChat());
        ivHistory.setOnClickListener(v -> showConversationHistory());
    }

    private void loadApiConfig() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        apiUrl = prefs.getString(KEY_API_URL, "");
        apiKey = prefs.getString(KEY_API_KEY, "");
        model = prefs.getString(KEY_MODEL, "glm-4-flash");

        if (apiUrl.isEmpty() || apiKey.isEmpty()) {
            showApiSetup();
        } else {
            showChat();
            startNewChat();
        }
    }

    private void showApiSetup() {
        layoutApiSetup.setVisibility(View.VISIBLE);
        rvChat.setVisibility(View.GONE);
        etMessage.setEnabled(false);
        ivSend.setEnabled(false);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        etApiUrl.setText(prefs.getString(KEY_API_URL, "https://open.bigmodel.cn/api/paas/v4/chat/completions"));
        etApiKey.setText(prefs.getString(KEY_API_KEY, ""));
        etModel.setText(prefs.getString(KEY_MODEL, "glm-4-flash"));
    }

    private void showChat() {
        layoutApiSetup.setVisibility(View.GONE);
        rvChat.setVisibility(View.VISIBLE);
        etMessage.setEnabled(true);
        ivSend.setEnabled(true);
    }

    private void saveApiConfig() {
        String url = etApiUrl.getText().toString().trim();
        String key = etApiKey.getText().toString().trim();
        String modelName = etModel.getText().toString().trim();

        if (url.isEmpty()) {
            etApiUrl.setError("请输入 API 地址");
            return;
        }
        if (key.isEmpty()) {
            etApiKey.setError("请输入 API Key");
            return;
        }
        if (modelName.isEmpty()) {
            modelName = "glm-4-flash";
        }

        SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
        editor.putString(KEY_API_URL, url);
        editor.putString(KEY_API_KEY, key);
        editor.putString(KEY_MODEL, modelName);
        editor.apply();

        this.apiUrl = url;
        this.apiKey = key;
        this.model = modelName;

        showChat();
        if (currentConversationId == -1) {
            startNewChat();
        }
        Toast.makeText(this, "配置已保存", Toast.LENGTH_SHORT).show();
    }

    private void startNewChat() {
        currentConversationId = -1;
        isNewConversation = true;
        conversationHistory.clear();
        adapter.setMessages(new ArrayList<>());
        tvTitle.setText("新对话");
        etMessage.setText("");
    }

    private void showConversationHistory() {
        List<ChatConversation> conversations = dbHelper.getAllConversations();

        if (conversations.isEmpty()) {
            Toast.makeText(this, "暂无历史聊天记录", Toast.LENGTH_SHORT).show();
            return;
        }

        // 使用对话框显示历史会话列表
        RecyclerView rvList = new RecyclerView(this);
        rvList.setLayoutManager(new LinearLayoutManager(this));
        rvList.setPadding(16, 16, 16, 16);
        rvList.setClipToPadding(false);

        ConversationAdapter convAdapter = new ConversationAdapter();
        convAdapter.setConversations(conversations);
        rvList.setAdapter(convAdapter);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("历史对话");
        builder.setView(rvList);
        builder.setNegativeButton("关闭", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        convAdapter.setListener(new ConversationAdapter.OnConversationClickListener() {
            @Override
            public void onClick(ChatConversation conversation) {
                dialog.dismiss();
                loadConversation(conversation);
            }

            @Override
            public void onDelete(ChatConversation conversation) {
                new AlertDialog.Builder(ChatActivity.this)
                        .setTitle("删除对话")
                        .setMessage("确定删除「" + conversation.getTitle() + "」？")
                        .setPositiveButton("删除", (d, w) -> {
                            dbHelper.deleteConversation(conversation.getId());
                            if (currentConversationId == conversation.getId()) {
                                startNewChat();
                            }
                            // 刷新列表
                            List<ChatConversation> updated = dbHelper.getAllConversations();
                            convAdapter.setConversations(updated);
                            if (updated.isEmpty()) {
                                dialog.dismiss();
                            }
                            Toast.makeText(ChatActivity.this, "已删除", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });
    }

    private void loadConversation(ChatConversation conversation) {
        currentConversationId = conversation.getId();
        isNewConversation = false;
        conversationHistory.clear();

        tvTitle.setText(conversation.getTitle());

        // 从数据库加载消息
        List<ChatMessage> messages = dbHelper.getMessagesByConversationId(currentConversationId);
        adapter.setMessages(messages);

        // 重建对话历史用于API请求
        for (ChatMessage msg : messages) {
            JsonObject jsonMsg = new JsonObject();
            jsonMsg.addProperty("role", msg.isUser() ? "user" : "assistant");
            jsonMsg.addProperty("content", msg.getContent());
            conversationHistory.add(jsonMsg);
        }

        if (!messages.isEmpty()) {
            rvChat.scrollToPosition(adapter.getLastPosition());
        }
    }

    private void sendMessage() {
        String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) return;

        etMessage.setText("");

        // 如果是新对话，先创建会话
        if (isNewConversation) {
            String title = text.length() > 20 ? text.substring(0, 20) + "..." : text;
            ChatConversation conv = new ChatConversation(title);
            String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
            conv.setCreatedAt(now);
            conv.setUpdatedAt(now);
            currentConversationId = dbHelper.insertConversation(conv);
            isNewConversation = false;
            tvTitle.setText(title);
        }

        // 记录发送时间
        long sendTime = System.currentTimeMillis();

        // 添加用户消息
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        ChatMessage userMsg = new ChatMessage(currentConversationId, ChatMessage.ROLE_USER, text, 0, now);
        long userMsgId = dbHelper.insertMessage(userMsg);
        userMsg.setId(userMsgId);
        adapter.addMessage(userMsg);
        rvChat.scrollToPosition(adapter.getLastPosition());

        // 添加到对话历史
        JsonObject apiUserMsg = new JsonObject();
        apiUserMsg.addProperty("role", "user");
        apiUserMsg.addProperty("content", text);
        conversationHistory.add(apiUserMsg);

        // 显示加载提示
        adapter.addMessage(new ChatMessage(ChatMessage.ROLE_ASSISTANT, "思考中..."));
        rvChat.scrollToPosition(adapter.getLastPosition());

        // 发送请求
        sendApiRequest(sendTime);
    }

    private void sendApiRequest(long sendTime) {
        executor.execute(() -> {
            try {
                JsonObject body = new JsonObject();
                body.addProperty("model", model);

                JsonArray messages = new JsonArray();
                for (JsonObject msg : conversationHistory) {
                    messages.add(msg);
                }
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

                Response response = httpClient.newCall(request).execute();
                String responseBody = response.body() != null ? response.body().string() : "";

                // 计算思考时间
                long thinkingTime = System.currentTimeMillis() - sendTime;

                if (response.isSuccessful()) {
                    JsonObject json = JsonParser.parseString(responseBody).getAsJsonObject();
                    JsonArray choices = json.getAsJsonArray("choices");
                    if (choices != null && choices.size() > 0) {
                        JsonObject firstChoice = choices.get(0).getAsJsonObject();
                        JsonObject message = firstChoice.getAsJsonObject("message");
                        String content = message.get("content").getAsString();

                        // 添加到对话历史
                        JsonObject assistantMsg = new JsonObject();
                        assistantMsg.addProperty("role", "assistant");
                        assistantMsg.addProperty("content", content);
                        conversationHistory.add(assistantMsg);

                        // 保存到数据库
                        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
                        ChatMessage dbMsg = new ChatMessage(currentConversationId, ChatMessage.ROLE_ASSISTANT, content, thinkingTime, now);
                        long msgId = dbHelper.insertMessage(dbMsg);
                        dbMsg.setId(msgId);

                        // 更新会话时间
                        dbHelper.updateConversationTime(currentConversationId);

                        handler.post(() -> {
                            removeLastMessage();
                            adapter.addMessage(dbMsg);
                            rvChat.scrollToPosition(adapter.getLastPosition());
                        });
                    } else {
                        handler.post(() -> {
                            removeLastMessage();
                            adapter.addMessage(new ChatMessage(ChatMessage.ROLE_ASSISTANT, "未收到有效回复"));
                            rvChat.scrollToPosition(adapter.getLastPosition());
                        });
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
                    handler.post(() -> {
                        removeLastMessage();
                        adapter.addMessage(new ChatMessage(ChatMessage.ROLE_ASSISTANT, "错误: " + finalError));
                        rvChat.scrollToPosition(adapter.getLastPosition());
                    });
                }
            } catch (IOException e) {
                handler.post(() -> {
                    removeLastMessage();
                    adapter.addMessage(new ChatMessage(ChatMessage.ROLE_ASSISTANT, "网络错误: " + e.getMessage()));
                    rvChat.scrollToPosition(adapter.getLastPosition());
                });
            }
        });
    }

    private void removeLastMessage() {
        adapter.removeLastMessage();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
