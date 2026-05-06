package com.cdcas.allinone;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.navigation.NavigationView;

import com.cdcas.allinone.auth.LoginActivity;
import com.cdcas.allinone.baseconv.BaseConverterActivity;
import com.cdcas.allinone.bmi.BmiActivity;
import com.cdcas.allinone.calculator.CalculatorActivity;
import com.cdcas.allinone.converter.UnitConverterActivity;
import com.cdcas.allinone.expense.ExpenseActivity;
import com.cdcas.allinone.music.MusicActivity;
import com.cdcas.allinone.note.NoteMainActivity;
import com.cdcas.allinone.password.PasswordGeneratorActivity;
import com.cdcas.allinone.pomodoro.PomodoroActivity;
import com.cdcas.allinone.qr.QrToolActivity;
import com.cdcas.allinone.random.RandomActivity;
import com.cdcas.allinone.settings.SettingsActivity;
import com.cdcas.allinone.timer.TimerActivity;
import com.cdcas.allinone.todo.TodoActivity;
import com.cdcas.allinone.translate.TranslateActivity;
import com.cdcas.allinone.tts.TtsActivity;
import com.cdcas.allinone.chat.ChatActivity;
import com.cdcas.allinone.video.VideoMainActivity;

import org.json.JSONObject;

import java.io.IOException;
import java.util.Calendar;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private TextView tvGreeting, tvSaying;
    private MaterialCardView cardNote, cardMusic, cardVideo, cardSettings, cardCalculator, cardTodo, cardQr,
            cardExpense, cardTranslate, cardPassword, cardConverter, cardTimer, cardBmi, cardTts, cardRandom, cardBaseconv, cardPomodoro, cardChat;
    private DrawerLayout drawerLayout;
    private NavigationView navView;
    private MaterialToolbar toolbar;

    private final OkHttpClient httpClient = new OkHttpClient();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int localSayingIndex = 0;

    /** 本地备用语录 */
    private static final String[] LOCAL_SAYINGS = {
            "生活不止眼前的苟且，还有诗和远方。",
            "愿你出走半生，归来仍是少年。",
            "世界上只有一种英雄主义，就是看清生活的真相之后依然热爱生活。",
            "人生如逆旅，我亦是行人。",
            "不乱于心，不困于情，不畏将来，不念过往。",
            "山高自有客行路，水深自有渡船人。",
            "星光不问赶路人，时光不负有心人。",
            "心若向阳，无畏悲伤。",
            "所有的大人都曾经是小孩，虽然只有少数人记得。",
            "你若盛开，清风自来。"
    };

    /** 10秒刷新一言的定时任务 */
    private final Runnable sayingRunnable = new Runnable() {
        @Override
        public void run() {
            fetchSaying();
            handler.postDelayed(this, 10_000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 检查是否已登录
        SharedPreferences prefs = getSharedPreferences("memo_app", MODE_PRIVATE);
        boolean isLoggedIn = prefs.getBoolean("is_logged_in", false);
        if (!isLoggedIn) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main_hub);
        
        // 处理全屏和状态栏
        View rootView = findViewById(R.id.drawer_layout);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            int navBarHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            
            // 为顶部 Toolbar 添加状态栏高度的 padding
            View toolbar = findViewById(R.id.toolbar);
            if (toolbar != null) {
                toolbar.setPadding(toolbar.getPaddingLeft(),
                    statusBarHeight + toolbar.getPaddingTop(),
                    toolbar.getPaddingRight(),
                    toolbar.getPaddingBottom());
            }
            
            // 为底部添加导航栏高度的 padding
            v.setPadding(v.getPaddingLeft(), 0, v.getPaddingRight(), navBarHeight);
            
            return insets;
        });
        
        initViews();
        setupDrawer();
        updateGreeting();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateGreeting();
        // 启动一言定时刷新
        handler.post(sayingRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 停止定时刷新，避免后台浪费资源
        handler.removeCallbacks(sayingRunnable);
    }

    private void initViews() {
        drawerLayout = findViewById(R.id.drawer_layout);
        navView = findViewById(R.id.nav_view);
        toolbar = findViewById(R.id.toolbar);

        tvGreeting = findViewById(R.id.tv_greeting);
        tvSaying = findViewById(R.id.tv_saying);
        cardNote = findViewById(R.id.card_note);
        cardMusic = findViewById(R.id.card_music);
        cardVideo = findViewById(R.id.card_video);
        cardSettings = findViewById(R.id.card_settings);
        cardCalculator = findViewById(R.id.card_calculator);
        cardTodo = findViewById(R.id.card_todo);
        cardQr = findViewById(R.id.card_qr);
        cardExpense = findViewById(R.id.card_expense);
        cardTranslate = findViewById(R.id.card_translate);
        cardPassword = findViewById(R.id.card_password);
        cardConverter = findViewById(R.id.card_converter);
        cardTimer = findViewById(R.id.card_timer);
        cardBmi = findViewById(R.id.card_bmi);
        cardTts = findViewById(R.id.card_tts);
        cardRandom = findViewById(R.id.card_random);
        cardBaseconv = findViewById(R.id.card_baseconv);
        cardPomodoro = findViewById(R.id.card_pomodoro);
        cardChat = findViewById(R.id.card_chat);

        cardNote.setOnClickListener(v -> startActivityWithAnim(NoteMainActivity.class));
        cardMusic.setOnClickListener(v -> startActivityWithAnim(MusicActivity.class));
        cardVideo.setOnClickListener(v -> startActivityWithAnim(VideoMainActivity.class));
        cardSettings.setOnClickListener(v -> startActivityWithAnim(SettingsActivity.class));
        cardCalculator.setOnClickListener(v -> startActivityWithAnim(CalculatorActivity.class));
        cardTodo.setOnClickListener(v -> startActivityWithAnim(TodoActivity.class));
        cardQr.setOnClickListener(v -> startActivityWithAnim(QrToolActivity.class));
        cardExpense.setOnClickListener(v -> startActivityWithAnim(ExpenseActivity.class));
        cardTranslate.setOnClickListener(v -> startActivityWithAnim(TranslateActivity.class));
        cardPassword.setOnClickListener(v -> startActivityWithAnim(PasswordGeneratorActivity.class));
        cardConverter.setOnClickListener(v -> startActivityWithAnim(UnitConverterActivity.class));
        cardTimer.setOnClickListener(v -> startActivityWithAnim(TimerActivity.class));
        cardBmi.setOnClickListener(v -> startActivityWithAnim(BmiActivity.class));
        cardTts.setOnClickListener(v -> startActivityWithAnim(TtsActivity.class));
        cardRandom.setOnClickListener(v -> startActivityWithAnim(RandomActivity.class));
        cardBaseconv.setOnClickListener(v -> startActivityWithAnim(BaseConverterActivity.class));
        cardPomodoro.setOnClickListener(v -> startActivityWithAnim(PomodoroActivity.class));
        cardChat.setOnClickListener(v -> startActivityWithAnim(ChatActivity.class));
    }

    private void setupDrawer() {
        setSupportActionBar(toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.drawer_open, R.string.drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        // 更新抽屉头部用户名
        SharedPreferences prefs = getSharedPreferences("memo_app", MODE_PRIVATE);
        String user = prefs.getString("current_user", "用户");
        TextView tvDrawerUsername = navView.getHeaderView(0).findViewById(R.id.tv_drawer_username);
        if (tvDrawerUsername != null) {
            tvDrawerUsername.setText(user);
        }

        navView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_settings) {
                startActivityWithAnim(SettingsActivity.class);
            }
            drawerLayout.closeDrawers();
            return true;
        });
    }

    /** 动态问候语：根据时段 + 登录用户名 */
    private void updateGreeting() {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        String greeting;

        if (hour < 6) {
            greeting = "夜深了，注意休息";
        } else if (hour < 12) {
            greeting = "早上好";
        } else if (hour < 14) {
            greeting = "中午好";
        } else if (hour < 18) {
            greeting = "下午好";
        } else {
            greeting = "晚上好";
        }

        SharedPreferences prefs = getSharedPreferences("memo_app", MODE_PRIVATE);
        String user = prefs.getString("current_user", "用户");
        tvGreeting.setText(greeting + "，" + user);
    }

    /** 请求一言API，失败时降级为本地语录 */
    private void fetchSaying() {
        Request request = new Request.Builder()
                .url("https://uapis.cn/api/v1/saying")
                .get()
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                showLocalSaying();
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful() || response.body() == null) {
                    showLocalSaying();
                    return;
                }
                String body = response.body().string();
                try {
                    JSONObject json = new JSONObject(body);
                    String content = json.optString("data", "");
                    if (content.isEmpty()) {
                        content = json.optString("hitokoto", "");
                    }
                    if (content.isEmpty()) {
                        showLocalSaying();
                        return;
                    }
                    String finalContent = content;
                    handler.post(() -> tvSaying.setText(finalContent));
                } catch (Exception e) {
                    showLocalSaying();
                }
            }
        });
    }

    /** 显示本地备用语录（轮播） */
    private void showLocalSaying() {
        String saying = LOCAL_SAYINGS[localSayingIndex % LOCAL_SAYINGS.length];
        localSayingIndex++;
        handler.post(() -> tvSaying.setText(saying));
    }

    /** 启动 Activity 并应用页面切换动画 */
    private void startActivityWithAnim(Class<?> cls) {
        startActivity(new Intent(this, cls));
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
    }
}
