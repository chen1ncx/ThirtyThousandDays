package com.YukioZola.ThirtyThousandDays;

import android.animation.ValueAnimator;
import android.animation.ObjectAnimator;
import android.animation.AnimatorSet;
import android.view.animation.AccelerateInterpolator;
import android.app.Activity;
import android.util.Log;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;

import org.json.JSONArray;
import org.json.JSONObject;
import java.time.temporal.ChronoUnit;

public class MainActivity extends Activity {

    static final int TOTAL = 30000;
    static final int BG = 0xFF000000;
    static final int CARD = 0xFF191A20;
    static final int CARD_SOFT = 0xFF24252C;
    static final int TEXT = 0xFFECEDF2;
    static final int MUTED = 0xFFA2A6B2;
    static final int ON_PRIMARY = 0xFF0D1524;

    static final String[] QUOTES = {
            "人生不过三万天，开心一天是一天",
            "过好每一天，就是我们活在世界上的意义"
    };

    static final String[] STAGE_NAMES = {"童蒙", "志学", "弱冠", "而立", "不惑", "知天命", "耳顺", "从心", "耄耋"};

    static class Palette {
        final String name;
        final int primary, accent, c1, c2;

        Palette(String name, int primary, int accent, int c1, int c2) {
            this.name = name;
            this.primary = primary;
            this.accent = accent;
            this.c1 = c1;
            this.c2 = c2;
        }
    }

    static final Palette[] PALETTES = {
            new Palette("星蓝", 0xFFA8C7FA, 0xFFD9C6FF, 0xFF27406B, 0xFF15233D),
            new Palette("薄荷", 0xFFA9DAB7, 0xFFC8EBC3, 0xFF1F3D2C, 0xFF12271C),
            new Palette("蜜桃", 0xFFFFB4AB, 0xFFFFD5C2, 0xFF4C2A25, 0xFF301815),
            new Palette("薰衣草", 0xFFD0BCFF, 0xFFBBD3FF, 0xFF372C60, 0xFF211B3A),
            new Palette("琥珀", 0xFFFFD8A8, 0xFFFFECC8, 0xFF4B3820, 0xFF312412),
            new Palette("樱粉", 0xFFFFB1C8, 0xFFFFD6E1, 0xFF4C2232, 0xFF33161F)
    };

    float density;
    FrameLayout root;

    class PageRoot extends FrameLayout {
        View stashed;
        PageRoot(Context c) { super(c); }

        @Override
        public void removeAllViews() {
            if (getChildCount() > 0) stashed = getChildAt(0);
            super.removeAllViews();
        }

        @Override
        public boolean dispatchGenericMotionEvent(MotionEvent ev) {
            if (ev.getActionMasked() == MotionEvent.ACTION_SCROLL) {
                float v = ev.getAxisValue(MotionEvent.AXIS_SCROLL);
                if (v == 0f) v = ev.getAxisValue(MotionEvent.AXIS_VSCROLL);
                if (v != 0f) {
                    rotaryScroll(-v * dp(56));
                    return true;
                }
            }
            return super.dispatchGenericMotionEvent(ev);
        }
    }
    SharedPreferences prefs;
    Palette pal;
    int palIdx;
    LocalDate birth;
    int nav = 0;
    long lastDay = -1;
    int quoteIdx = 0;
    boolean wasStopped = false;
    boolean animateIn = true;
    boolean roundScreen = false;
    final java.util.ArrayList<String> logs = new java.util.ArrayList<>();

    void log(String tag, String msg) {
        try {
            String t = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
                    .format(new java.util.Date());
            logs.add(t + " " + tag + ": " + msg);
            while (logs.size() > 150) logs.remove(0);
        } catch (Throwable ignored) {
        }
    }

    String logsText() {
        StringBuilder sb = new StringBuilder();
        for (String l : logs) sb.append(l).append('\n');
        return sb.toString();
    }

    FrameLayout settingsCache;
    ScrollView settingsSv;
    ScalingList settingsSl;
    int settingsScrollY = 0;
    boolean cdDeleting = false;
    int keepScrollY = -1;
    static int pendingNav = 0;

    // picker state
    int pkY = 1995, pkM = 6, pkD = 15;
    TextView tvY, tvM, tvD, pkHint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        density = getResources().getDisplayMetrics().density;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        prefs = getSharedPreferences("days3w", MODE_PRIVATE);
        quoteIdx = (prefs.getInt("quote", -1) + 1) % QUOTES.length;
        prefs.edit().putInt("quote", quoteIdx).apply();
        palIdx = Math.max(0, Math.min(PALETTES.length - 1, prefs.getInt("theme", 0)));
        pal = PALETTES[palIdx];

        int lastVer = prefs.getInt("lastVersionCode", -1);
        int curVer = versionCode();
        if (lastVer == -1) {
            prefs.edit().putInt("lastVersionCode", curVer).apply();
        } else if (curVer > lastVer) {
            prefs.edit().putInt("lastVersionCode", curVer).apply();
            unlockAch("update");
        }

        root = new PageRoot(this);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        root.setBackgroundColor(BG);
        root.setHapticFeedbackEnabled(false);
        root.setSoundEffectsEnabled(false);
        setContentView(root);

        int shape = prefs.getInt("shape", 0);
        roundScreen = shape == 1 || (shape == 0 && detectedRound());

        if (pendingNav == 13) {
            pendingNav = 0;
            buildDevice();
            return;
        }

        if (roundScreen) unlockAch("roundy");

        if (birth != null) {
            LocalDate now0 = LocalDate.now();
            if (birth.getMonthValue() == now0.getMonthValue()
                    && birth.getDayOfMonth() == now0.getDayOfMonth()) {
                unlockAch("birthday");
            }
        }

        log("app", "启动 " + versionName() + " (" + versionCode() + ")");
        log("app", "设备 " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
                + " / Android " + android.os.Build.VERSION.RELEASE);
        log("app", "屏幕 " + screenRes() + " " + densityStr()
                + " " + (roundScreen ? "圆" : "方"));
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            log("crash", e.getClass().getSimpleName() + ": " + e.getMessage());
            StringBuilder sb = new StringBuilder();
            for (StackTraceElement el : e.getStackTrace()) {
                sb.append("    at ").append(el).append('\n');
                if (sb.length() > 1200) break;
            }
            log("crash", sb.toString());
            prefs.edit().putString("lastCrash", logsText()).apply();
        });

        String b = prefs.getString("birth", null);
        if (b != null) {
            try {
                birth = LocalDate.parse(b);
                LocalDate t = LocalDate.now();
                pkY = birth.getYear();
                pkM = birth.getMonthValue();
                pkD = birth.getDayOfMonth();
            } catch (Exception ignored) {
                birth = null;
            }
        }
        if (birth == null) buildPicker();
        else buildMain();
        if (nav != 0 && nav != 1) glassifyIfDeepPage();
        if (savedInstanceState == null) playSplash();
        // 启动时检查有没有到期的漂流瓶（会发系统通知）
        checkBottomsBack();
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == 77) buildFontPicker();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (wasStopped) {
            wasStopped = false;
            quoteIdx = (prefs.getInt("quote", -1) + 1) % QUOTES.length;
            prefs.edit().putInt("quote", quoteIdx).apply();
            if (birth != null) {
                animateIn = true;
                buildMain();
                return;
            }
        }
        if (birth != null && nav == 0 && lastDay > 0 && dayNumber() != lastDay) {
            buildMain();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        wasStopped = true;
    }

    boolean detectedRound() {
        return (getResources().getConfiguration().screenLayout & Configuration.SCREENLAYOUT_ROUND_MASK)
                == Configuration.SCREENLAYOUT_ROUND_YES;
    }

    int sidePad() {
        int w = getResources().getDisplayMetrics().widthPixels;
        return roundScreen ? Math.round(w * 0.115f) : dp(12);
    }

    int topPad(int squareDp) {
        int w = getResources().getDisplayMetrics().widthPixels;
        return roundScreen ? Math.round(w * 0.075f) : dp(squareDp);
    }

    // ---------- helpers ----------

    int glass(int color, float dark, float alpha) {
        int r = (int) (Color.red(color) * dark);
        int g = (int) (Color.green(color) * dark);
        int b = (int) (Color.blue(color) * dark);
        return Color.argb((int) (255 * alpha), r, g, b);
    }

    int dp(float v) {
        return Math.round(v * density);
    }

    // 以 215dp 高为基准做屏幕自适应（215dp≈本机 430px）
    float screenScale() {
        float hDp = getResources().getDisplayMetrics().heightPixels / density;
        return Math.max(0.88f, Math.min(1.28f, hDp / 215f));
    }

    int sdp(float v) {
        return Math.round(dp(v) * screenScale());
    }

    float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v * typeScale(),
                getResources().getDisplayMetrics());
    }

    static final float TYPE_SCALE = 0.95f;
    Typeface miRegular, miMedium;

    float typeScale() {
        return TYPE_SCALE;
    }

    Typeface uiTypeface(boolean medium) {
        Typeface cf = loadCustomFace();
        if (cf != null) return cf;

        if (miRegular == null) {
            try {
                miRegular = getResources().getFont(R.font.misans);
            } catch (Throwable ignored) {
                miRegular = Typeface.create("sans-serif", Typeface.NORMAL);
            }
            try {
                miMedium = getResources().getFont(R.font.misans_medium);
            } catch (Throwable ignored) {
                miMedium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
            }
        }
        return medium ? miMedium : miRegular;
    }

    TextView tv(String s, float sizeSp, int color, boolean medium) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp * typeScale());
        t.setTextColor(color);
        t.setTypeface(uiTypeface(medium));
        return t;
    }

    GradientDrawable round(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    GradientDrawable pill(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(200));
        return g;
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setBaselineAligned(false);
        return l;
    }

    LinearLayout.LayoutParams lp(int w, int h, int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h < 0 ? ViewGroup.LayoutParams.WRAP_CONTENT : h);
        p.topMargin = dp(topDp);
        return p;
    }

    void add(ViewGroup parent, View v, int hDp, int topDp) {
        parent.addView(v, lp(ViewGroup.LayoutParams.MATCH_PARENT, hDp, topDp));
    }

    Bitmap lastPageRaw;
    Bitmap glassBackdrop;
    int glassBackdropNav = -1;

    Bitmap snapshotRoot() {
        try {
            int w = root.getWidth(), h = root.getHeight();
            if (w <= 0 || h <= 0) return null;
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(b));
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    // 二三级页面统一套玻璃：背景模糊图 + 玻璃面板
    void glassifyIfDeepPage() {
        int n = nav;
        if (n == 0 || n == 1) return;
        if (root.getChildCount() == 0) return;
        if (root.getChildCount() == 1 && "glasshost".equals(root.getChildAt(0).getTag())) return;

        final boolean reentry = glassBackdropNav == n;
        if (!reentry) {
            Bitmap shot = null;
            if (root instanceof PageRoot && ((PageRoot) root).stashed != null) {
                View prev = ((PageRoot) root).stashed;
                int pw = prev.getWidth() > 0 ? prev.getWidth() : getResources().getDisplayMetrics().widthPixels;
                int ph = prev.getHeight() > 0 ? prev.getHeight() : getResources().getDisplayMetrics().heightPixels;
                try {
                    Bitmap b = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888);
                    prev.draw(new Canvas(b));
                    shot = b;
                } catch (Throwable ignored) {
                }
            }
            if (shot == null) shot = lastPageRaw;
            glassBackdrop = shot == null ? null : blurBitmap(shot, 24f);
            glassBackdropNav = n;
        }

        FrameLayout host = new FrameLayout(this);
        Bitmap bd = glassBackdrop;
        if (bd != null) {
            ImageView bg = new ImageView(this);
            bg.setImageBitmap(bd);
            bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
            host.addView(bg, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        View scrim = new View(this);
        scrim.setBackgroundColor(0xB0000000);
        host.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        GradientDrawable body = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x12FFFFFF, 0x0AFFFFFF});

        FrameLayout panel = new FrameLayout(this);
        panel.setBackground(body);

        java.util.ArrayList<View> kids = new java.util.ArrayList<>();
        for (int i = 0; i < root.getChildCount(); i++) kids.add(root.getChildAt(i));
        root.removeAllViews();
        for (View v : kids) {
            panel.addView(v, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        int inset = roundScreen ? Math.round(getResources().getDisplayMetrics().widthPixels * 0.02f) : 0;
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        panelLp.setMargins(0, roundScreen ? inset : 0, 0, 0);
        host.addView(panel, panelLp);
        root.addView(host, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        host.setTag("glasshost");

        // 只有真正进入新页面才播动画；同页重建（切主题、切开关）不播
        if (!reentry) {
            host.setAlpha(0f);
            panel.setTranslationY(dp(22));
            panel.setAlpha(0f);
            host.animate().alpha(1f).setDuration(170).start();
            panel.animate().translationY(0f).alpha(1f).setDuration(250)
                    .setInterpolator(new DecelerateInterpolator(1.7f)).start();
        }
    }

    void tap(View v, final Runnable r) {
        v.setClickable(true);
        v.setOnClickListener(x -> {
            if (v instanceof TextView) {
                CharSequence cs = ((TextView) v).getText();
                String label = cs == null ? "" : cs.toString().replace('\n', ' ');
                if (label.length() > 24) label = label.substring(0, 24);
                log("click", label);
            }
            if (nav != 0) lastPageRaw = snapshotRoot();

            // 返回/完成：先播退场动画再切页
            String label = "";
            if (v instanceof TextView) {
                CharSequence cs = ((TextView) v).getText();
                label = cs == null ? "" : cs.toString().trim();
            }
            boolean isBack = label.equals("返回") || label.equals("完成");
            final View current = root.getChildCount() > 0 ? root.getChildAt(0) : null;
            if (isBack && current != null) {
                current.animate().alpha(0f).translationY(dp(18))
                        .setDuration(150)
                        .withEndAction(() -> {
                            r.run();
                            glassifyIfDeepPage();
                        }).start();
                return;
            }

            r.run();
            glassifyIfDeepPage();
        });
    }

    void show() {
        if (birth == null) buildPicker();
        else buildMain();
    }

    // ---------- date maths ----------

    long dayNumber() {
        return ChronoUnit.DAYS.between(birth, LocalDate.now()) + 1;
    }

    int stageIndex() {
        LocalDate today = LocalDate.now();
        int stage = 0;
        for (int i = 0; i <= 8; i++) {
            if (!today.isBefore(birth.plusYears(10L * i))) stage = i;
        }
        return stage;
    }

    long toBirthday() {
        LocalDate today = LocalDate.now();
        LocalDate nb = birth.withYear(today.getYear());
        if (nb.isBefore(today)) nb = birth.withYear(today.getYear() + 1);
        return ChronoUnit.DAYS.between(today, nb);
    }

    // ---------- screens ----------



    // ---------- 番茄钟 ----------
    int pomoPhase = 0;               // 0 空闲 1 学习 2 短休息 3 长休息
    int pomoRound = 1;
    boolean pomoRunning = false;
    long pomoEndAt = 0L;
    long pomoRemainMs = 0L;
    TextView pomoMainLabel;
    PomodoroRing pomoRing;
    final android.os.Handler pomoHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());

    int focusMin() { return prefs.getInt("pomoFocus", 25); }
    int shortMin() { return prefs.getInt("pomoShort", 5); }
    int longMin() { return prefs.getInt("pomoLong", 15); }
    int roundsTotal() { return prefs.getInt("pomoRounds", 4); }

    long pomoDurationMs() {
        if (pomoPhase == 2) return shortMin() * 60000L;
        if (pomoPhase == 3) return longMin() * 60000L;
        return focusMin() * 60000L;
    }

    long pomoRemainingMs() {
        if (pomoRunning) return Math.max(0L, pomoEndAt - System.currentTimeMillis());
        if (pomoRemainMs > 0) return pomoRemainMs;
        return pomoDurationMs();
    }

    String mmss(long ms) {
        long sec = (ms + 999L) / 1000L;
        return String.format("%02d:%02d", sec / 60, sec % 60);
    }

    String pomoPhaseName() {
        if (pomoPhase == 1) return "学习中";
        if (pomoPhase == 2) return "短休息";
        if (pomoPhase == 3) return "长休息";
        return "准备开始";
    }

    String pomoLabel() {
        if (pomoPhase == 0) return "开始";
        return (pomoRunning ? "" : "暂停 ") + mmss(pomoRemainingMs());
    }

    void pomoVibrate() {
        try {
            android.os.Vibrator v = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v == null) return;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                v.vibrate(android.os.VibrationEffect.createWaveform(
                        new long[]{0, 240, 160, 240}, -1));
            } else {
                v.vibrate(900);
            }
        } catch (Exception ignored) {
        }
    }

    void pomoStart() {
        unlockAch("sedulous");
        if (pomoPhase == 0) {
            pomoPhase = 1;
            pomoRound = 1;
            pomoRemainMs = pomoDurationMs();
        } else if (pomoRemainMs <= 0) {
            pomoRemainMs = pomoDurationMs();
        }
        pomoEndAt = System.currentTimeMillis() + pomoRemainMs;
        pomoRunning = true;
        pomoTick();
    }

    void pomoPause() {
        if (!pomoRunning) return;
        pomoRemainMs = Math.max(0L, pomoEndAt - System.currentTimeMillis());
        pomoRunning = false;
        pomoHandler.removeCallbacksAndMessages(null);
        refreshPomoViews();
        showPomoNotification();
    }

    void pomoStop() {
        pomoRunning = false;
        pomoPhase = 0;
        pomoRound = 1;
        pomoRemainMs = 0L;
        pomoHandler.removeCallbacksAndMessages(null);
        refreshPomoViews();
        hidePomoNotification();
    }

    void pomoFinish() {
        pomoRunning = false;
        pomoHandler.removeCallbacksAndMessages(null);
        pomoVibrate();
        if (pomoPhase == 1) {
            boolean longBreak = roundsTotal() > 0 && pomoRound % roundsTotal() == 0;
            pomoPhase = longBreak ? 3 : 2;
            Toast.makeText(this, longBreak ? "学习完成，进入长休息" : "学习完成，休息一下",
                    Toast.LENGTH_SHORT).show();
        } else {
            pomoRound++;
            pomoPhase = 1;
            Toast.makeText(this, "休息结束，开始第 " + pomoRound + " 轮", Toast.LENGTH_SHORT).show();
        }
        pomoRemainMs = pomoDurationMs();
        pomoEndAt = System.currentTimeMillis() + pomoRemainMs;
        pomoRunning = true;
        pomoTick();
    }


    // ---------- 番茄钟通知 ----------
    static final String POMO_CHANNEL = "pomodoro";

    void ensurePomoChannel() {
        if (android.os.Build.VERSION.SDK_INT < 26) return;
        android.app.NotificationManager nm =
                (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (nm.getNotificationChannel(POMO_CHANNEL) == null) {
            android.app.NotificationChannel ch = new android.app.NotificationChannel(
                    POMO_CHANNEL, "番茄钟", android.app.NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("计时进行中的剩余时间");
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
    }

    void showPomoNotification() {
        try {
            ensurePomoChannel();
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;

            String title = pomoPhaseName();
            String text = mmss(pomoRemainingMs()) + " · " + roundLabelText();

            android.app.Notification.Builder b = (android.os.Build.VERSION.SDK_INT >= 26)
                    ? new android.app.Notification.Builder(this, POMO_CHANNEL)
                    : new android.app.Notification.Builder(this);
            b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setOngoing(pomoRunning)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(false);

            android.content.Intent it = new android.content.Intent(this, MainActivity.class);
            it.setFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
            android.app.PendingIntent pi = android.app.PendingIntent.getActivity(
                    this, 0, it, android.app.PendingIntent.FLAG_UPDATE_CURRENT);
            b.setContentIntent(pi);

            if (android.os.Build.VERSION.SDK_INT >= 21) {
                b.setProgress((int) (pomoDurationMs() / 1000), (int) (pomoRemainingMs() / 1000), false);
            }
            nm.notify(1001, b.build());
        } catch (Throwable ignored) {
        }
    }

    void hidePomoNotification() {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(1001);
        } catch (Throwable ignored) {
        }
    }

    String roundLabelText() {
        return "第 " + pomoRound + " / " + roundsTotal() + " 轮";
    }

    void pomoTick() {
        pomoHandler.removeCallbacksAndMessages(null);
        if (!pomoRunning) {
            refreshPomoViews();
            return;
        }
        long left = pomoEndAt - System.currentTimeMillis();
        if (left <= 0) {
            pomoFinish();
            return;
        }
        refreshPomoViews();
        showPomoNotification();
        pomoHandler.postDelayed(this::pomoTick, 250);
    }

    void refreshPomoViews() {
        if (pomoRing != null) pomoRing.invalidate();
        if (pomoMainLabel != null) {
            pomoMainLabel.setText(pomoLabel());
            pomoMainLabel.setTextColor(pomoPhase == 0 ? MUTED : pal.primary);
        }
    }

    class PomodoroRing extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF arc = new RectF();
        final RectF tmpRect = new RectF();

        PomodoroRing(Context c) {
            super(c);
            t.setTypeface(uiTypeface(true));
            t.setTextAlign(Paint.Align.CENTER);
        }

        float progressFrac() {
            float total = Math.max(1L, pomoDurationMs());
            return Math.min(1f, Math.max(0f, pomoRemainingMs() / total));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            int accent = pomoPhase == 0 ? MUTED : pal.primary;

            if (roundScreen) {
                drawRoundRing(canvas, w, h, accent);
            } else {
                drawSquareRing(canvas, w, h, accent);
            }

            if (pomoRunning) postInvalidateOnAnimation();
        }

        // 圆屏：满屏圆环（Wear 圆形规范）
        void drawRoundRing(Canvas canvas, float w, float h, int accent) {
            float cx = w / 2f, cy = h / 2f;
            float radius = Math.min(w, h) / 2f - dp(9);
            float stroke = dp(6);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(stroke);
            p.setColor(CARD);
            canvas.drawCircle(cx, cy, radius, p);

            arc.set(cx - radius, cy - radius, cx + radius, cy + radius);
            p.setColor(accent);
            canvas.drawArc(arc, -90f, 360f * progressFrac(), false, p);
            p.setStyle(Paint.Style.FILL);

            t.setColor(MUTED);
            t.setTextSize(dp(9));
            canvas.drawText("番茄钟", cx, cy - dp(58), t);

            t.setColor(TEXT);
            t.setTextSize(dp(34));
            canvas.drawText(mmss(pomoRemainingMs()), cx, cy + dp(9), t);

            t.setColor(accent);
            t.setTextSize(dp(9));
            canvas.drawText(pomoPhaseName(), cx, cy + dp(27), t);

            t.setColor(MUTED);
            t.setTextSize(dp(8));
            canvas.drawText(roundLabel(), cx, cy + dp(42), t);
        }

        // 方屏：沿圆角矩形描边，顶部留缺口（照搬 WearPomodoro SquareTimerLayout）
        void drawSquareRing(Canvas canvas, float w, float h, int accent) {
            float padH = dp(8), padV = dp(12), stroke = dp(8);
            float inset = stroke / 2f;
            float l = padH + inset, rgt = w - padH - inset;
            float top = padV + inset, bottom = h - padV - inset;
            float radius = Math.min(dp(24), Math.min((rgt - l) / 2f, (bottom - top) / 2f));
            float centerX = (l + rgt) / 2f;

            Path outline = new Path();
            outline.moveTo(centerX, top);
            outline.lineTo(rgt - radius, top);
            tmpRect.set(rgt - 2 * radius, top, rgt, top + 2 * radius);
            outline.arcTo(tmpRect, -90f, 90f, false);
            outline.lineTo(rgt, bottom - radius);
            tmpRect.set(rgt - 2 * radius, bottom - 2 * radius, rgt, bottom);
            outline.arcTo(tmpRect, 0f, 90f, false);
            outline.lineTo(l + radius, bottom);
            tmpRect.set(l, bottom - 2 * radius, l + 2 * radius, bottom);
            outline.arcTo(tmpRect, 90f, 90f, false);
            outline.lineTo(l, top + radius);
            tmpRect.set(l, top, l + 2 * radius, top + 2 * radius);
            outline.arcTo(tmpRect, 180f, 90f, false);
            outline.lineTo(centerX, top);
            outline.close();

            PathMeasure pm = new PathMeasure(outline, true);
            float len = pm.getLength();
            float halfGap = Math.min(dp(36), len / 4f);
            Path track = new Path();
            pm.getSegment(halfGap, len - halfGap, track, true);
            pm.setPath(track, false);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(stroke);
            p.setColor(CARD);
            canvas.drawPath(track, p);

            float frac = progressFrac();
            if (frac > 0f) {
                Path ind = new Path();
                pm.getSegment(0f, pm.getLength() * frac, ind, true);
                p.setColor(accent);
                canvas.drawPath(ind, p);
            }
            p.setStyle(Paint.Style.FILL);

            t.setColor(MUTED);
            t.setTextSize(dp(9));
            canvas.drawText("番茄钟", centerX, h * 0.145f, t);

            t.setColor(accent);
            t.setTextSize(dp(10));
            canvas.drawText(pomoPhaseName(), centerX, h * 0.26f, t);

            t.setColor(TEXT);
            t.setTextSize(dp(34));
            canvas.drawText(mmss(pomoRemainingMs()), centerX, h * 0.46f, t);

            t.setColor(MUTED);
            t.setTextSize(dp(8));
            canvas.drawText(roundLabel(), centerX, h * 0.90f, t);
        }

        String roundLabel() {
            return "第 " + pomoRound + " / " + roundsTotal() + " 轮";
        }
    }

    boolean pomoStartOnSettings = false;
    boolean pomoSettingsVisited = false;

    class Pager extends FrameLayout {
        final View[] pages;
        int idx;
        float downX, downY;

        Pager(View[] p) {
            super(MainActivity.this);
            pages = p;
            for (View v : p) {
                addView(v, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
            settle();
        }

        void settle() {
            for (int i = 0; i < pages.length; i++) {
                pages[i].animate().cancel();
                pages[i].setTranslationX(0f);
                pages[i].setVisibility(i == idx ? VISIBLE : GONE);
            }
        }

        void show(int n) {
            if (n < 0 || n >= pages.length || n == idx) return;
            hideKeyboard();
            final View out = pages[idx], in = pages[n];
            int w = getWidth() > 0 ? getWidth() : dp(320);
            in.setVisibility(VISIBLE);
            in.setTranslationX(n > idx ? w : -w);
            in.animate().translationX(0f).setDuration(180).start();
            out.animate().translationX(n > idx ? -w : w).setDuration(180).start();
            idx = n;
            postDelayed(this::settle, 200);
        }

        @Override
        public void requestDisallowInterceptTouchEvent(boolean b) {
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getX();
                    downY = e.getY();
                    break;
                case MotionEvent.ACTION_MOVE: {
                    float dx = Math.abs(e.getX() - downX), dy = Math.abs(e.getY() - downY);
                    if (dx > dp(12) && dx > dy * 1.3f) return true;
                    break;
                }
            }
            return false;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_UP: {
                    float dx = e.getX() - downX, dy = e.getY() - downY;
                    if (Math.abs(dx) > dp(36) && Math.abs(dx) > Math.abs(dy)) {
                        show(idx + (dx < 0 ? 1 : -1));
                    }
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    settle();
                    return true;
            }
            return true;
        }
    }

    void buildPomodoro() {
        nav = 19;
        root.removeAllViews();
        View[] pages = {pomoTimerPage(), pomoSettingsPage()};
        Pager pager = new Pager(pages);
        root.addView(pager, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (pomoStartOnSettings) {
            pomoStartOnSettings = false;
            pager.post(() -> pager.show(1));
        }
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    View pomoTimerPage() {
        FrameLayout page = new FrameLayout(this);
        page.setBackgroundColor(BG);

        pomoRing = new PomodoroRing(this);
        page.addView(pomoRing, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout btns = row();
        btns.setGravity(Gravity.CENTER);

        final TextView runBtn = tv(pomoRunning ? "暂停" : "开始", 9, ON_PRIMARY, true);
        runBtn.setGravity(Gravity.CENTER);
        runBtn.setBackground(round(pal.primary, 100));
        tap(runBtn, () -> {
            if (pomoRunning) pomoPause();
            else pomoStart();
            buildPomodoro();
        });
        btns.addView(runBtn, new LinearLayout.LayoutParams(dp(56), dp(28)));

        TextView stopBtn = tv("停止", 9, TEXT, true);
        stopBtn.setGravity(Gravity.CENTER);
        stopBtn.setBackground(round(CARD, 100));
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(dp(56), dp(28));
        stopLp.leftMargin = dp(6);
        tap(stopBtn, () -> {
            pomoStop();
            buildPomodoro();
        });
        btns.addView(stopBtn, stopLp);

        int screenH = getResources().getDisplayMetrics().heightPixels;
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        blp.topMargin = roundScreen ? (int) (screenH * 0.60f) : (int) (screenH * 0.56f);
        page.addView(btns, blp);

        TextView backBtn = tv("返回", 9, MUTED, false);
        backBtn.setGravity(Gravity.CENTER);
        backBtn.setBackground(round(CARD, 100));
        tap(backBtn, this::buildMain);
        FrameLayout.LayoutParams backLp = new FrameLayout.LayoutParams(dp(56), dp(26));
        backLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        backLp.topMargin = blp.topMargin + dp(34);
        page.addView(backBtn, backLp);

        return page;
    }

    View pomoSettingsPage() {
        LinearLayout c = column();
        c.setPadding(sidePad(), dp(10), sidePad(), dp(10));

        c.addView(tv("番茄钟设置", 11, TEXT, true));
        c.addView(tv("往右滑回到计时", 8, MUTED, false), lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 2));

        c.addView(tv("学习时长（分钟）", 9, MUTED, false), lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        final EditText focus = numField(focusMin());
        add(c, focus, dp(30), 4);

        c.addView(tv("短休息（分钟）", 9, MUTED, false), lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        final EditText shortB = numField(shortMin());
        add(c, shortB, dp(30), 4);

        c.addView(tv("长休息（分钟）", 9, MUTED, false), lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        final EditText longB = numField(longMin());
        add(c, longB, dp(30), 4);

        c.addView(tv("几轮学习后长休息", 9, MUTED, false), lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        final EditText rounds = numField(roundsTotal());
        add(c, rounds, dp(30), 4);

        TextView save = tv("保存", 9.5f, ON_PRIMARY, true);
        save.setGravity(Gravity.CENTER);
        save.setBackground(round(pal.primary, 100));
        tap(save, () -> {
            prefs.edit()
                    .putInt("pomoFocus", clampInt(focus, 1, 120, 25))
                    .putInt("pomoShort", clampInt(shortB, 1, 60, 5))
                    .putInt("pomoLong", clampInt(longB, 1, 120, 15))
                    .putInt("pomoRounds", clampInt(rounds, 1, 12, 4))
                    .apply();
            pomoStop();
            Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show();
            buildPomodoro();
        });
        add(c, save, dp(32), 10);

        bottomSafe(c);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.addView(c, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    void buildPomodoroSettings() {
        pomoStartOnSettings = true;
        buildPomodoro();
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    EditText numField(int value) {
        EditText et = new EditText(this);
        et.setText(String.valueOf(value));
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10 * typeScale());
        et.setTypeface(uiTypeface(false));
        et.setTextColor(TEXT);
        et.setSingleLine(true);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setBackground(round(CARD, 100));
        et.setPadding(dp(12), dp(4), dp(12), dp(4));
        et.setIncludeFontPadding(false);
        return et;
    }

    int clampInt(EditText et, int min, int max, int def) {
        try {
            int v = Integer.parseInt(et.getText().toString().trim());
            return Math.max(min, Math.min(max, v));
        } catch (Exception e) {
            return def;
        }
    }

    // ---------- 启动动画 ----------
    void playSplash() {
        try {
            final int hPx = getResources().getDisplayMetrics().heightPixels;
            int size = Math.round(Math.min(getResources().getDisplayMetrics().widthPixels, hPx) * 0.44f);

            final ImageView icon = new ImageView(this);
            icon.setImageResource(R.drawable.splash_icon);

            TextView brand = tv("3万天", 11, pal.primary, true);
            brand.setLetterSpacing(0.16f);
            brand.setGravity(Gravity.CENTER);

            // 图标严格居中：容器就是图标大小，文字浮在图标下方
            FrameLayout stack = new FrameLayout(this);
            stack.setLayoutParams(new FrameLayout.LayoutParams(size, size));
            stack.addView(icon, new FrameLayout.LayoutParams(size, size));
            brand.setTranslationY(size + dp(8));
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, -2);
            blp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            stack.addView(brand, blp);

            final FrameLayout splash = new FrameLayout(this);
            splash.setBackgroundColor(BG);
            FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.gravity = Gravity.CENTER;
            splash.addView(stack, slp);
            root.addView(splash, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            stack.setAlpha(0f);
            // 以图标中心为缩放原点，避免放大时整体偏上
            final int iconCenterY = size / 2;
            stack.setPivotX(size / 2f);
            stack.setPivotY(size / 2f);

            ObjectAnimator fadeIn = ObjectAnimator.ofFloat(stack, "alpha", 0f, 1f);
            fadeIn.setDuration(260);

            ObjectAnimator growX = ObjectAnimator.ofFloat(stack, "scaleX", 1f, 3.2f);
            ObjectAnimator growY = ObjectAnimator.ofFloat(stack, "scaleY", 1f, 3.2f);
            ObjectAnimator fadeOut = ObjectAnimator.ofFloat(stack, "alpha", 1f, 0f);
            ObjectAnimator fadeBg = ObjectAnimator.ofFloat(splash, "alpha", 1f, 0f);

            AnimatorSet grow = new AnimatorSet();
            grow.playTogether(growX, growY, fadeOut, fadeBg);
            grow.setDuration(980);
            grow.setInterpolator(new DecelerateInterpolator(1.25f));
            grow.setStartDelay(560);

            AnimatorSet set = new AnimatorSet();
            set.playTogether(fadeIn, grow);
            set.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator a) {
                    try {
                        root.removeView(splash);
                    } catch (Throwable ignored) {
                    }
                }
            });
            set.start();
        } catch (Throwable ignored) {
        }
    }

    void buildMain() {
        nav = 0;
        settingsBackdrop = null;
        settingsCache = null;
        settingsScrollY = 0;
        settingsSv = null;
        settingsSl = null;
        lastDay = dayNumber();
        root.removeAllViews();

        // 主界面底色：顶部带一点主色光的深色渐变，和设置页玻璃呼应
        View pageBg = new View(this);
        GradientDrawable bgd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{(pal.primary & 0x00FFFFFF) | 0x1F000000, 0xFF0B0C0F});
        pageBg.setBackground(bgd);
        root.addView(pageBg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final ScalingList slv = roundScreen ? new ScalingList(dp(10)) : null;
        BounceScrollView sv = new BounceScrollView();
        sv.setVerticalScrollBarEnabled(false);

        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(10), sidePad(), 0);

        // header
        LinearLayout head = row();
        TextView brand = tv("3万天", 11, pal.primary, true);
        brand.setLetterSpacing(0.16f);
        TextView themeBtn = tv("设置", 10, TEXT, true);
        themeBtn.setBackground(pill(0x1FFFFFFF));
        themeBtn.setPadding(dp(10), dp(4), dp(10), dp(4));
        tap(themeBtn, this::buildSettings);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        head.addView(brand, bp);
        head.addView(themeBtn);

        long days = dayNumber();
        if (days > TOTAL) unlockAch("longevity");
        long remain = TOTAL - days;
        float pct = Math.min(1f, days / (float) TOTAL);
        int stage = stageIndex();
        LocalDate sStart = birth.plusYears(10L * stage);
        LocalDate sEnd = birth.plusYears(10L * (stage + 1));
        long stageDay = ChronoUnit.DAYS.between(sStart, LocalDate.now()) + 1;
        long stageLen = ChronoUnit.DAYS.between(sStart, sEnd);
        float stagePct = Math.max(0f, Math.min(1f, stageDay / (float) stageLen));

        // hero card
        LinearLayout hero = column();
        hero.setPadding(dp(15), dp(10), dp(15), dp(11));
        GradientDrawable hbg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{pal.c1, pal.c2});
        hbg.setCornerRadius(dp(26));
        hero.setBackground(hbg);

        TextView kicker = tv("人生第", 10, 0xCCFFFFFF, false);
        kicker.setLetterSpacing(0.1f);
        LinearLayout numRow = row();
        numRow.setGravity(Gravity.CENTER_VERTICAL);
        final boolean animate = animateIn;
        animateIn = false;
        TextView num = tv(Long.toString(Math.max(0, days)), 32, 0xFFFFFFFF, true);
        num.setLetterSpacing(-0.01f);
        TextView unit = tv("天", 12, 0xB8FFFFFF, true);
        unit.setPadding(dp(4), dp(7), 0, 0);
        numRow.addView(num);
        numRow.addView(unit);

        View numSpacer = new View(this);
        numRow.addView(numSpacer, new LinearLayout.LayoutParams(0, 1, 1f));

        Chevron arrow = new Chevron();
        tap(arrow, this::buildCalendar);
        LinearLayout.LayoutParams arrowLp = new LinearLayout.LayoutParams(dp(22), dp(22));
        arrowLp.leftMargin = dp(4);
        arrowLp.topMargin = dp(4);
        numRow.addView(arrow, arrowLp);

        Bar bar = new Bar(pal.primary, pal.accent, dp(5), 0x33FFFFFF, animate ? 0f : pct);
        if (animate) {
            bar.animateTo(pct, 1050);
        }
        LinearLayout barWrap = new LinearLayout(this);
        barWrap.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(5)));

        LinearLayout legend = row();
        TextView l1 = tv(String.format("已走过 %.1f%%", pct * 100f), 9, 0xB8FFFFFF, false);
        TextView l2 = tv(remain >= 0 ? String.format("还剩 %d 天", remain) : String.format("已超过 %d 天", -remain),
                9, 0xB8FFFFFF, false);
        l1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        legend.addView(l1);
        legend.addView(l2);

        hero.addView(kicker);
        hero.addView(numRow, lp(ViewGroup.LayoutParams.WRAP_CONTENT, -1, 0));
        hero.addView(barWrap, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 12));
        hero.addView(legend, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));

        View divider = new View(this);
        divider.setBackgroundColor(0x26FFFFFF);
        hero.addView(divider, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(1), 10));

        LocalTime nowTime = LocalTime.now();
        int leftToday = 24 * 60 - (nowTime.getHour() * 60 + nowTime.getMinute());
        String hh = String.valueOf(leftToday / 60);
        String mm = String.format("%02d", leftToday % 60);
        String combo = hh + " h " + mm + " m";
        SpannableString comboStr = new SpannableString(combo);
        int hStart = hh.length() + 1;
        int mStart = hStart + 1 + 1 + mm.length() + 1;
        comboStr.setSpan(new RelativeSizeSpan(0.5f), hStart, hStart + 1, 0);
        comboStr.setSpan(new RelativeSizeSpan(0.5f), mStart, mStart + 1, 0);
        comboStr.setSpan(new ForegroundColorSpan(0xB8FFFFFF), hStart, hStart + 1, 0);
        comboStr.setSpan(new ForegroundColorSpan(0xB8FFFFFF), mStart, mStart + 1, 0);

        TextView todayLabel = tv("今天还剩", 8.5f, 0xC7FFFFFF, false);
        todayLabel.setGravity(Gravity.LEFT);
        TextView todayNum = tv("", 22, 0xFFFFFFFF, true);
        todayNum.setText(comboStr);
        todayNum.setGravity(Gravity.LEFT);
        todayNum.setIncludeFontPadding(false);
        hero.addView(todayLabel, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        hero.addView(todayNum, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 2));

        if (leftToday <= 270 && diaryOf(LocalDate.now()).isEmpty()) {
            TextView prompt = tv("写一写今日小日记", 9, pal.primary, true);
            prompt.setGravity(Gravity.CENTER);
            prompt.setBackground(pill(0x40000000));
            prompt.setPadding(dp(14), dp(6), dp(14), dp(6));
            tap(prompt, () -> {
                nav = 12;
                buildDiaryEdit(LocalDate.now());
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            plp.gravity = Gravity.CENTER_HORIZONTAL;
            plp.topMargin = dp(8);
            hero.addView(prompt, plp);

            TextView promptHint = tv("记录一下今天的日常", 8, 0x99FFFFFF, false);
            hero.addView(promptHint, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 5));
        }

        // stage card
        LinearLayout stageCard = column();
        stageCard.setPadding(dp(14), dp(12), dp(14), dp(13));
        stageCard.setBackground(rowCardBg());

        LinearLayout stageTop = row();
        TextView stLabel = tv("第 " + (stage + 1) + " 个历程", 10, pal.primary, true);
        TextView stRange = tv(String.format("%d – %d 岁", stage * 10, stage * 10 + 10), 9, MUTED, false);
        stLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stageTop.addView(stLabel);
        stageTop.addView(stRange);

        TextView stName = tv(STAGE_NAMES[stage], 20, TEXT, true);
        Bar stBar = new Bar(pal.primary, pal.accent, dp(4), 0x1FFFFFFF, stagePct);

        LinearLayout stageBottom = row();
        TextView b1 = tv(String.format("本程 %d%%", Math.round(stagePct * 100)), 8.5f, MUTED, false);
        TextView b2 = tv(String.format("还有 %d 天", Math.max(0, stageLen - stageDay)), 8.5f, MUTED, false);
        b1.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stageBottom.addView(b1);
        stageBottom.addView(b2);

        stageCard.addView(stageTop);
        stageCard.addView(stName, lp(ViewGroup.LayoutParams.WRAP_CONTENT, -1, 2));
        stageCard.addView(stBar, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(4), 9));
        stageCard.addView(stageBottom, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 7));

        // grid card
        LinearLayout gridCard = column();
        gridCard.setPadding(dp(14), dp(12), dp(14), dp(13));
        gridCard.setBackground(rowCardBg());
        LinearLayout gridTop = row();
        TextView gLabel = tv("人生格子", 10, TEXT, true);
        TextView gHint = tv("1 格 = 100 天", 8, MUTED, false);
        gLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        gridTop.addView(gLabel);
        gridTop.addView(gHint);
        Dots dots = new Dots(pal, days);
        gridCard.addView(gridTop);
        gridCard.addView(dots, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(74), 9));

        // stats
        LinearLayout statsCard = column();
        statsCard.setPadding(dp(14), dp(9), dp(14), dp(10));
        statsCard.setBackground(rowCardBg());
        statsCard.addView(statRow("还剩", Math.max(0, remain) + " 天", 0));
        statsCard.addView(statRow("距生日", toBirthday() + " 天", 7));

        final LinearLayout cdCard = column();
        cdCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        cdCard.setBackground(rowCardBg());
        LinearLayout cdHead = row();
        TextView cdTitle = tv("倒数日", 9, MUTED, false);
        cdTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final java.util.ArrayList<View> marks = new java.util.ArrayList<>();
        final TextView minus = tv("\u2212", 11, 0xFFFFB4AB, true);
        minus.setGravity(Gravity.CENTER);
        minus.setBackground(pill(cdDeleting ? 0x33FFB4AB : 0x1AFFB4AB));
        LinearLayout.LayoutParams minusLp = new LinearLayout.LayoutParams(dp(20), dp(20));
        minusLp.rightMargin = dp(6);
        tap(minus, () -> {
            cdDeleting = !cdDeleting;
            minus.setBackground(pill(cdDeleting ? 0x33FFB4AB : 0x1AFFB4AB));
            for (View m : marks) m.setVisibility(cdDeleting ? View.VISIBLE : View.GONE);
        });

        TextView plus = tv("+", 11, ON_PRIMARY, true);
        plus.setGravity(Gravity.CENTER);
        plus.setBackground(pill(pal.primary));
        LinearLayout.LayoutParams plusLp = new LinearLayout.LayoutParams(dp(20), dp(20));
        tap(plus, this::buildCountdownAdd);
        cdHead.addView(cdTitle);
        cdHead.addView(minus, minusLp);
        cdHead.addView(plus, plusLp);
        cdCard.addView(cdHead);

        JSONArray cds = countdowns();
        for (int i = 0; i < cds.length(); i++) {
            JSONObject o = cds.optJSONObject(i);
            if (o == null) continue;
            final String nm = o.optString("name", "倒数日");
            final String dateStr = o.optString("date", "");
            LocalDate d0;
            try {
                d0 = LocalDate.parse(dateStr);
            } catch (Exception e) {
                continue;
            }
            long left = ChronoUnit.DAYS.between(LocalDate.now(), d0);
            final LinearLayout r = row();
            r.setPadding(dp(6), dp(4), dp(6), dp(4));
            TextView n = tv(nm, 10.5f, TEXT, false);
            n.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView v = tv(left >= 0 ? "还有 " + left + " 天" : "已过 " + (-left) + " 天", 10,
                    left >= 0 ? pal.primary : MUTED, true);
            final TextView del = tv("\u00d7", 12, 0xFFFFB4AB, true);
            del.setPadding(dp(8), 0, dp(2), 0);
            del.setVisibility(cdDeleting ? View.VISIBLE : View.GONE);
            r.addView(n);
            r.addView(v);
            r.addView(del);
            marks.add(del);
            tap(r, () -> {
                if (!cdDeleting) return;
                JSONArray a = countdowns();
                JSONArray b = new JSONArray();
                for (int k = 0; k < a.length(); k++) {
                    JSONObject it = a.optJSONObject(k);
                    if (it == null) continue;
                    if (nm.equals(it.optString("name")) && dateStr.equals(it.optString("date"))) continue;
                    b.put(it);
                }
                saveCountdowns(b);
                cdCard.removeView(r);
                marks.remove(del);
                if (marks.isEmpty()) {
                    cdDeleting = false;
                    minus.setVisibility(View.GONE);
                    minus.setBackground(pill(0x1AFFB4AB));
                }
            });
            cdCard.addView(r, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 4));
        }
        if (marks.isEmpty()) minus.setVisibility(View.GONE);

        TextView foot = tv(QUOTES[quoteIdx], 8, MUTED, false);
        foot.setGravity(Gravity.CENTER);

        col.addView(head);

        final ViewGroup body = slv != null ? slv : column();
        add(body, hero, -1, 10);
        add(body, stageCard, -1, 8);
        add(body, gridCard, -1, 8);
        add(body, statsCard, -1, 8);
        LinearLayout bottleCard = row();
        bottleCard.setBackground(rowCardBg());
        bottleCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        BottleIcon bottleIcon = new BottleIcon();
        bottleCard.addView(bottleIcon, new LinearLayout.LayoutParams(dp(30), dp(30)));
        LinearLayout bottleTexts = column();
        bottleTexts.addView(tv("漂流瓶", 12, TEXT, true));
        LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        btLp.leftMargin = dp(10);
        bottleCard.addView(bottleTexts, btLp);
        View bottleDot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(0xFFFF4D4F);
        bottleDot.setBackground(dotBg);
        bottleDot.setVisibility(prefs.getBoolean("bottleUnread", false) ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(7), dp(7));
        dotLp.rightMargin = dp(6);
        bottleCard.addView(bottleDot, dotLp);
        bottleCard.addView(tv("\u203A", 16, MUTED, true));
        tap(bottleCard, this::buildBottle);
        add(body, bottleCard, -1, 8);

        LinearLayout pomoCard = row();
        pomoCard.setBackground(rowCardBg());
        pomoCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout pomoTexts = column();
        pomoTexts.addView(tv("番茄钟", 12, TEXT, true));
        TextView pomoSub = tv("专注每一天", 8.5f, MUTED, false);
        pomoTexts.addView(pomoSub, lp(ViewGroup.LayoutParams.WRAP_CONTENT, -1, 2));
        pomoCard.addView(pomoTexts,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pomoMainLabel = tv(pomoLabel(), 10, pomoPhase == 0 ? MUTED : pal.primary, true);
        pomoCard.addView(pomoMainLabel);
        tap(pomoCard, this::buildPomodoro);
        add(body, pomoCard, -1, 8);

        LinearLayout schedCard = row();
        schedCard.setBackground(rowCardBg());
        schedCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout schedTexts = column();
        schedTexts.addView(tv("日程", 12, TEXT, true));
        schedCard.addView(schedTexts,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        schedCard.addView(tv(scheduleLabel(), 10, MUTED, false));
        tap(schedCard, this::buildSchedule);
        add(body, schedCard, -1, 8);

        add(body, cdCard, -1, 8);

        add(body, foot, -1, 12);
        add(body, new View(this), dp(2), 0);

        if (slv != null) {
            col.addView(slv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            root.addView(col);
            final ScrollBar sb = new ScrollBar(slv);
            slv.indicator = sb;
            root.addView(sb, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            sv.addView(body, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            root.addView(col);
            addIndicator(sv);
        }

        if (keepScrollY >= 0) {
            final int target = keepScrollY;
            keepScrollY = -1;
            if (slv != null) {
                slv.post(() -> {
                    slv.offset = Math.max(0, Math.min(slv.maxOffset(), target));
                    slv.applyTransform();
                });
            } else {
                sv.post(() -> sv.scrollTo(0, target));
            }
        }
    }

    View lastScroller;

    void rotaryScroll(float dy) {
        View target = lastScroller;
        if (target != null && (!target.isAttachedToWindow() || target.getVisibility() != View.VISIBLE)) {
            target = null;
            lastScroller = null;
        }
        if (target != null) {
            doScroll(target, dy);
            return;
        }
        target = findScrollable(root);
        if (target != null) {
            lastScroller = target;
            doScroll(target, dy);
        }
    }

    void doScroll(View target, float dy) {
        if (target instanceof ScrollView) {
            ((ScrollView) target).smoothScrollBy(0, (int) dy);
        } else if (target instanceof ScalingList) {
            ScalingList s = (ScalingList) target;
            s.offset = Math.max(0f, Math.min(s.maxOffset(), s.offset + dy));
            s.applyTransform();
        }
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_SCROLL) {
            float v = ev.getAxisValue(MotionEvent.AXIS_SCROLL);
            if (v == 0f) v = ev.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (v != 0f) {
                rotaryScroll(-v * dp(56));
                return true;
            }
        }
        return super.onGenericMotionEvent(ev);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_SCROLL) {
            float v = ev.getAxisValue(MotionEvent.AXIS_SCROLL);
            if (v == 0f) v = ev.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (v != 0f) {
                rotaryScroll(-v * dp(56));
                return true;
            }
        }
        return super.dispatchGenericMotionEvent(ev);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_SCROLL) {
            float v = ev.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (v == 0f) v = ev.getAxisValue(MotionEvent.AXIS_SCROLL);
            if (v != 0f) {
                scrollActive(-v * dp(52));
                return true;
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    void scrollActive(float dy) {
        View target = findScrollable(root);
        if (target == null) return;
        if (target instanceof ScrollView) {
            ((ScrollView) target).smoothScrollBy(0, (int) dy);
        } else if (target instanceof ScalingList) {
            ScalingList s = (ScalingList) target;
            float n = Math.max(0f, Math.min(s.maxOffset(), s.offset + dy));
            s.offset = n;
            s.applyTransform();
        }
    }

    View findScrollable(ViewGroup g) {
        if (g == null) return null;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c.getVisibility() != View.VISIBLE) continue;
            if (c instanceof ScrollView) {
                View child = ((ScrollView) c).getChildAt(0);
                if (child != null && child.getHeight() > c.getHeight()) return c;
            } else if (c instanceof ScalingList) {
                ScalingList s = (ScalingList) c;
                if (s.contentHeight() > s.getHeight()) return s;
            }
            if (c instanceof ViewGroup) {
                View r = findScrollable((ViewGroup) c);
                if (r != null) return r;
            }
        }
        return null;
    }

    void addIndicator(final ScrollView sc) {
        lastScroller = sc;
        final ScrollBar sb = new ScrollBar(sc);
        root.addView(sb, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        sc.getViewTreeObserver().addOnScrollChangedListener(sb::bump);
    }

    void hideKeyboard() {
        try {
            android.view.inputmethod.InputMethodManager im =
                    (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (im != null) im.hideSoftInputFromWindow(getWindow().getDecorView().getWindowToken(), 0);
        } catch (Exception ignored) {
        }
    }

    void bottomSafe(ViewGroup parent) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(2)));
    }

    void buildDeviceInfo() {
        nav = 16;
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), dp(12));
        col.addView(head("设备信息", "返回", this::buildAbout));

        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        String[][] rows = {
                {"机型", android.os.Build.BRAND + " " + android.os.Build.MODEL},
                {"厂商", android.os.Build.MANUFACTURER},
                {"系统", "Android " + android.os.Build.VERSION.RELEASE + "（API " + android.os.Build.VERSION.SDK_INT + "）"},
                {"分辨率", dm.widthPixels + " × " + dm.heightPixels + " px"},
                {"密度", (int) dm.densityDpi + " dpi · " + dm.density + "x"},
                {"屏幕形状", roundScreen ? "圆形" : "方形"},
                {"应用版本", versionName() + "（" + versionCode() + "）"},
                {"设备", android.os.Build.DEVICE + " / " + android.os.Build.PRODUCT},
        };
        for (String[] r : rows) {
            LinearLayout card = column();
            card.setBackground(round(CARD, 18));
            card.setPadding(dp(13), dp(9), dp(13), dp(9));
            card.addView(tv(r[0], 9.5f, MUTED, false));
            card.addView(tv(r[1], 11, TEXT, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 3));
            add(col, card, -1, 7);
        }
        bottomSafe(col);
        sv.addView(col);
        root.addView(sv);
        addIndicator(sv);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    View statRow(String label, String value, int topDp) {
        LinearLayout r = row();
        r.setPadding(0, dp(topDp), 0, 0);
        TextView l = tv(label, 9, MUTED, false);
        TextView v = tv(value, 13, pal.primary, true);
        l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(l);
        r.addView(v);
        return r;
    }

    void buildShape() {
        nav = 5;
        root.removeAllViews();
        boolean detected = detectedRound();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("屏幕形状", "返回", this::buildSettings));

        int mode = prefs.getInt("shape", 0);
        col.addView(shapeOption(detected ? "自动（检测到圆屏）" : "自动（检测到方屏）", mode == 0, 0),
                lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(40), 12));
        col.addView(shapeOption("圆屏", mode == 1, 1), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(40), 6));
        col.addView(shapeOption("方屏", mode == 2, 2), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(40), 6));
        root.addView(col);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    View shapeOption(String label, boolean active, final int mode) {
        LinearLayout r = row();
        r.setBackground(round(CARD, 20));
        r.setPadding(dp(14), 0, dp(14), 0);
        TextView t = tv(label, 12, active ? TEXT : MUTED, true);
        TextView mark = tv(active ? "\u2713" : "", 13, pal.primary, true);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(t);
        r.addView(mark);
        tap(r, () -> {
            prefs.edit().putInt("shape", mode).apply();
            settingsCache = null;
            roundScreen = mode == 1 || (mode == 0 && detectedRound());
            if (roundScreen) unlockAch("roundy");
            buildSettings();
        });
        return r;
    }

    // ---------- picker ----------

    View pickerRow(String unit, TextView label, Runnable minus, Runnable plus) {
        LinearLayout r = row();
        r.setBackground(round(CARD_SOFT, 18));
        r.setPadding(dp(5), dp(3), dp(5), dp(3));
        TextView m = tv("−", 15, pal.primary, true);
        m.setGravity(Gravity.CENTER);
        m.setBackground(pill(0x14FFFFFF));
        m.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView p = tv("+", 15, pal.primary, true);
        p.setGravity(Gravity.CENTER);
        p.setBackground(pill(0x14FFFFFF));
        p.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(28)));
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        label.setTextColor(TEXT);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setGravity(Gravity.CENTER);
        label.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tap(m, minus);
        tap(p, plus);
        r.addView(m);
        r.addView(label);
        r.addView(p);
        return r;
    }

    void buildPicker() {
        nav = 4;
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView brand = tv("3万天", 10, MUTED, true);
        brand.setGravity(Gravity.CENTER);
        brand.setLetterSpacing(0.2f);
        TextView title = tv("你的生日", 18, pal.primary, true);
        title.setGravity(Gravity.CENTER);
        TextView sub = tv(" ", 8, MUTED, false);
        sub.setGravity(Gravity.CENTER);

        tvY = tv(pkY + " 年", 15, TEXT, true);
        tvM = tv(pkM + " 月", 15, TEXT, true);
        tvD = tv(pkD + " 日", 15, TEXT, true);
        pkHint = sub;

        View rowY = pickerRow("年", tvY, this::yearMinus, this::yearPlus);
        View rowM = pickerRow("月", tvM, this::monthMinus, this::monthPlus);
        View rowD = pickerRow("日", tvD, this::dayMinus, this::dayPlus);

        TextView go = tv("开始计算", 14, ON_PRIMARY, true);
        go.setGravity(Gravity.CENTER);
        go.setBackground(round(pal.primary, 100));
        tap(go, () -> {
            LocalDate d = LocalDate.of(pkY, pkM, Math.min(pkD, LocalDate.of(pkY, pkM, 1).lengthOfMonth()));
            if (d.isAfter(LocalDate.now())) {
                Toast.makeText(this, "生日不能晚于今天", Toast.LENGTH_SHORT).show();
                return;
            }
            birth = d;
            prefs.edit().putString("birth", d.toString()).apply();
            buildMain();
        });

        col.addView(brand);
        col.addView(title, lp(ViewGroup.LayoutParams.WRAP_CONTENT, -1, 2));
        col.addView(rowY, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(32), 9));
        col.addView(rowM, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(32), 5));
        col.addView(rowD, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(32), 5));
        col.addView(go, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(36), 10));

        sv.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv);
        addIndicator(sv);

            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    void clampDay() {
        int max = LocalDate.of(pkY, pkM, 1).lengthOfMonth();
        if (pkD > max) pkD = max;
        if (pkD < 1) pkD = 1;
    }

    void refreshPicker() {
        tvY.setText(pkY + " 年");
        tvM.setText(pkM + " 月");
        tvD.setText(pkD + " 日");
    }

    void yearMinus() {
        pkY = Math.max(1930, pkY - 1);
        clampDay();
        refreshPicker();
    }

    void yearPlus() {
        pkY = Math.min(LocalDate.now().getYear(), pkY + 1);
        clampDay();
        refreshPicker();
    }

    void monthMinus() {
        pkM = pkM == 1 ? 12 : pkM - 1;
        clampDay();
        refreshPicker();
    }

    void monthPlus() {
        pkM = pkM == 12 ? 1 : pkM + 1;
        clampDay();
        refreshPicker();
    }

    void dayMinus() {
        pkD = pkD == 1 ? LocalDate.of(pkY, pkM, 1).lengthOfMonth() : pkD - 1;
        refreshPicker();
    }

    void dayPlus() {
        pkD = pkD == LocalDate.of(pkY, pkM, 1).lengthOfMonth() ? 1 : pkD + 1;
        refreshPicker();
    }

    // ---------- theme screen ----------

    LinearLayout head(String titleText, String actionText, Runnable action) {
        LinearLayout head = row();
        TextView title = tv(titleText, 15, TEXT, true);
        TextView act = tv(actionText, 10, ON_PRIMARY, true);
        act.setBackground(round(pal.primary, 100));
        act.setPadding(dp(12), dp(5), dp(12), dp(5));
        tap(act, action);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);
        head.addView(act);
        return head;
    }

    // ---------- 设置行：质感卡片 ----------
    android.graphics.drawable.Drawable rowCardBg() {
        GradientDrawable body = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x2EFFFFFF, 0x1FFFFFFF});
        body.setCornerRadius(sdp(20));
        return body;
    }

    android.graphics.drawable.Drawable glassBadge() {
        GradientDrawable body = new GradientDrawable();
        body.setShape(GradientDrawable.OVAL);
        body.setColors(new int[]{0x2EFFFFFF, 0x12FFFFFF});
        return body;
    }

    Bitmap settingsBackdrop;

    Bitmap captureBackdrop() {
        try {
            int w = root.getWidth(), h = root.getHeight();
            if (w <= 0 || h <= 0) return null;
            Bitmap raw = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(raw));
            return blurBitmap(raw, 25f);
        } catch (Throwable t) {
            return null;
        }
    }

    android.renderscript.RenderScript rsCache;

    Bitmap blurBitmap(Bitmap src, float radius) {
        try {
            if (rsCache == null) {
                rsCache = android.renderscript.RenderScript.create(getApplicationContext());
            }
            // 先缩小再模糊，速度快很多
            int w = src.getWidth(), h = src.getHeight();
            int sw = Math.max(1, w / 3), sh = Math.max(1, h / 3);
            Bitmap small = Bitmap.createScaledBitmap(src, sw, sh, true);

            android.renderscript.Allocation in =
                    android.renderscript.Allocation.createFromBitmap(rsCache, small);
            android.renderscript.Allocation out =
                    android.renderscript.Allocation.createTyped(rsCache, in.getType());
            android.renderscript.ScriptIntrinsicBlur blur =
                    android.renderscript.ScriptIntrinsicBlur.create(rsCache,
                            android.renderscript.Element.U8_4(rsCache));
            blur.setRadius(Math.min(25f, Math.max(1f, radius)));
            blur.setInput(in);
            blur.forEach(out);
            out.copyTo(small);
            in.destroy();
            out.destroy();
            blur.destroy();

            return Bitmap.createScaledBitmap(small, w, h, true);
        } catch (Throwable t) {
            return src;
        }
    }

    void pressFx(final View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                    break;
            }
            return false;
        });
    }

    static final int IC_CAL = 0, IC_WATCH = 1, IC_UPDATE = 2, IC_PALETTE = 3,
            IC_STAR = 4, IC_HEART = 5, IC_CHAT = 6, IC_INFO = 7, IC_FONT = 8;

    class MiniIcon extends View {
        final int type;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();

        MiniIcon(int type) {
            super(MainActivity.this);
            this.type = type;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1.6f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(pal.primary);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f;
            float u = Math.min(w, h) * 0.32f;
            switch (type) {
                case IC_CAL:
                    r.set(cx - u, cy - u * 0.85f, cx + u, cy + u);
                    c.drawRoundRect(r, u * 0.28f, u * 0.28f, p);
                    c.drawLine(cx - u, cy - u * 0.3f, cx + u, cy - u * 0.3f, p);
                    c.drawLine(cx - u * 0.45f, cy - u * 1.15f, cx - u * 0.45f, cy - u * 0.7f, p);
                    c.drawLine(cx + u * 0.45f, cy - u * 1.15f, cx + u * 0.45f, cy - u * 0.7f, p);
                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(cx, cy + u * 0.42f, u * 0.16f, p);
                    p.setStyle(Paint.Style.STROKE);
                    break;
                case IC_WATCH:
                    c.drawCircle(cx, cy, u * 0.72f, p);
                    c.drawLine(cx, cy - u * 0.9f, cx, cy - u * 1.35f, p);
                    c.drawLine(cx, cy + u * 0.9f, cx, cy + u * 1.35f, p);
                    c.drawLine(cx, cy, cx + u * 0.45f, cy + u * 0.35f, p);
                    break;
                case IC_UPDATE:
                    c.drawLine(cx, cy - u * 0.95f, cx, cy + u * 0.45f, p);
                    c.drawLine(cx, cy + u * 0.45f, cx - u * 0.5f, cy - u * 0.05f, p);
                    c.drawLine(cx, cy + u * 0.45f, cx + u * 0.5f, cy - u * 0.05f, p);
                    c.drawLine(cx - u * 0.85f, cy + u * 1.1f, cx + u * 0.85f, cy + u * 1.1f, p);
                    break;
                case IC_PALETTE: {
                    // 调色板：圆盘挖掉一个拇指孔，盘面点几坨颜料
                    Path base = new Path();
                    base.addCircle(cx - u * 0.08f, cy, u * 0.92f, Path.Direction.CW);
                    Path bite = new Path();
                    bite.addCircle(cx + u * 0.62f, cy + u * 0.62f, u * 0.40f, Path.Direction.CW);
                    base.op(bite, Path.Op.DIFFERENCE);
                    c.drawPath(base, p);

                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(cx - u * 0.42f, cy - u * 0.30f, u * 0.13f, p);
                    c.drawCircle(cx + u * 0.06f, cy - u * 0.46f, u * 0.13f, p);
                    c.drawCircle(cx + u * 0.46f, cy - u * 0.14f, u * 0.13f, p);
                    c.drawCircle(cx - u * 0.16f, cy + u * 0.30f, u * 0.13f, p);
                    p.setStyle(Paint.Style.STROKE);
                    break;
                }
                case IC_STAR: {
                    android.graphics.Path path = new android.graphics.Path();
                    for (int i = 0; i < 10; i++) {
                        double ang = -Math.PI / 2 + i * Math.PI / 5;
                        float rad = (i % 2 == 0) ? u * 1.0f : u * 0.44f;
                        float x = (float) (cx + Math.cos(ang) * rad);
                        float y = (float) (cy + Math.sin(ang) * rad);
                        if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                    }
                    path.close();
                    c.drawPath(path, p);
                    break;
                }
                case IC_HEART: {
                    android.graphics.Path path = new android.graphics.Path();
                    path.moveTo(cx, cy + u * 0.85f);
                    path.cubicTo(cx - u * 1.15f, cy + u * 0.05f, cx - u * 0.6f, cy - u * 1.0f, cx, cy - u * 0.45f);
                    path.cubicTo(cx + u * 0.6f, cy - u * 1.0f, cx + u * 1.15f, cy + u * 0.05f, cx, cy + u * 0.85f);
                    c.drawPath(path, p);
                    break;
                }
                case IC_CHAT:
                    r.set(cx - u, cy - u * 0.8f, cx + u, cy + u * 0.55f);
                    c.drawRoundRect(r, u * 0.35f, u * 0.35f, p);
                    c.drawLine(cx - u * 0.35f, cy + u * 0.55f, cx - u * 0.5f, cy + u * 1.0f, p);
                    break;
                case IC_FONT: {
                    Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
                    tp.setColor(p.getColor());
                    tp.setTextAlign(Paint.Align.CENTER);
                    tp.setTypeface(uiTypeface(true));
                    tp.setTextSize(u * 1.9f);
                    c.drawText("A", cx, cy + u * 0.62f, tp);
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(cx - u * 0.7f, cy + u * 0.95f, cx + u * 0.7f, cy + u * 0.95f, p);
                    break;
                }
                default:
                    c.drawCircle(cx, cy, u * 0.95f, p);
                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(cx, cy - u * 0.42f, u * 0.14f, p);
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(cx, cy - u * 0.12f, cx, cy + u * 0.55f, p);
                    break;
            }
        }
    }

    View rowItem(String label, int iconType, Runnable action) {
        LinearLayout r = row();
        r.setBackground(rowCardBg());
        r.setPadding(dp(12), 0, dp(12), 0);

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(sdp(22), sdp(22));
        r.addView(new MiniIcon(iconType), blp);

        TextView t = tv(label, 13, TEXT, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
        tlp.leftMargin = dp(11);
        r.addView(t, tlp);

        TextView chev = tv("\u203A", 16, 0x66FFFFFF, false);
        r.addView(chev);

        tap(r, action);
        pressFx(r);
        return r;
    }

    View rowItem(String label, Runnable action) {
        return rowItem(label, IC_INFO, action);
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        try {
            float sc = base.getSharedPreferences("days3w", MODE_PRIVATE).getFloat("uiScale", 1f);
            if (sc != 1f) {
                Configuration override = new Configuration();
                override.densityDpi = Math.round(
                        base.getResources().getDisplayMetrics().densityDpi * sc);
                // 用 applyOverrideConfiguration 而不是 createConfigurationContext，
                // 否则系统会认为配置一直在变，触发无限重建（屏幕反复刷新）
                applyOverrideConfiguration(override);
            }
        } catch (Throwable ignored) {
        }
    }

    View settingsPanel;

    void exitSettings() {
        final View host = settingsCache;
        if (host == null || settingsPanel == null) {
            buildMain();
            return;
        }
        host.animate().alpha(0f).setDuration(160).start();
        settingsPanel.animate().translationY(dp(26)).alpha(0f).setDuration(180)
                .withEndAction(() -> {
                    settingsCache = null;
                    settingsPanel = null;
                    buildMain();
                }).start();
    }

    void enterSettingsAnim(final View host, final View panel) {
        host.setAlpha(0f);
        panel.setTranslationY(dp(22));
        panel.setAlpha(0f);
        host.animate().alpha(1f).setDuration(170).start();
        panel.animate().translationY(0f).alpha(1f).setDuration(250)
                .setInterpolator(new DecelerateInterpolator(1.7f)).start();
    }

    void buildSettings() {
        nav = 1;
        if (settingsBackdrop == null || nav != 1) {
            Bitmap bd = captureBackdrop();
            if (bd != null) settingsBackdrop = bd;
        }
        if (settingsCache != null) {
            root.removeAllViews();
            root.addView(settingsCache, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (settingsPanel != null) enterSettingsAnim(settingsCache, settingsPanel);
            return;
        }
        if (settingsSv != null) {
            settingsScrollY = settingsSv.getScrollY();
            settingsSv = null;
        }
        if (settingsSl != null) {
            settingsScrollY = (int) settingsSl.offset;
            settingsSl = null;
        }
        root.removeAllViews();
        View glow = new View(this);
        android.graphics.RadialGradient grad = new android.graphics.RadialGradient(
                getResources().getDisplayMetrics().widthPixels / 2f,
                dp(90),
                getResources().getDisplayMetrics().widthPixels * 0.75f,
                new int[]{(pal.primary & 0x00FFFFFF) | 0x1C000000, 0x00000000},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        glow.setBackground(new android.graphics.drawable.ShapeDrawable(
                new android.graphics.drawable.shapes.RectShape()) {{
            getPaint().setShader(grad);
        }});
        root.addView(glow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("设置", "完成", this::exitSettings));
        View listView;
        final ScrollBar[] sbHolder = {null};
        if (roundScreen) {
            ScalingList sl = new ScalingList();
            sl.addView(rowItem("修改生日日期", IC_CAL, this::buildPicker), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
            sl.addView(rowItem("设备与交互", IC_WATCH, this::buildDevice), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
            sl.addView(rowItem("检查更新", IC_UPDATE, this::buildUpdate), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
            sl.addView(rowItem("主题色", IC_PALETTE, this::buildThemes), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
            sl.addView(rowItem("成就", IC_STAR, this::buildAchievements), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
            sl.addView(rowItem("赞赏", IC_HEART, () -> {
                unlockAch("donate");
                buildDonate();
            }), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
            sl.addView(rowItem("反馈", IC_CHAT, this::buildFeedback), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
            sl.addView(rowItem("关于", IC_INFO, this::buildAbout), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
            View tail = new View(this);
            sl.addView(tail, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(18)));
            listView = sl;
            settingsSl = sl;
            final ScrollBar sb = new ScrollBar(sl);
            sl.indicator = sb;
            sbHolder[0] = sb;
            final ScalingList slRef = sl;
        } else {
            ScrollView sc = new ScrollView(this);
            sc.setVerticalScrollBarEnabled(false);
            sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
            LinearLayout list = column();
            list.addView(rowItem("修改生日日期", IC_CAL, this::buildPicker), lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(58), sdp(6)));
            list.addView(rowItem("设备与交互", IC_WATCH, this::buildDevice), lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(58), sdp(6)));
            list.addView(rowItem("检查更新", IC_UPDATE, this::buildUpdate), lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(58), sdp(6)));
            list.addView(rowItem("主题色", IC_PALETTE, this::buildThemes), lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(58), sdp(6)));
            list.addView(rowItem("成就", IC_STAR, this::buildAchievements), lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(58), sdp(6)));
            list.addView(rowItem("赞赏", IC_HEART, () -> {
                unlockAch("donate");
                buildDonate();
            }), lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(58), sdp(6)));
            list.addView(rowItem("反馈", IC_CHAT, this::buildFeedback), lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(58), sdp(6)));
            list.addView(rowItem("关于", IC_INFO, this::buildAbout), lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(58), sdp(6)));
            list.setPadding(0, 0, 0, dp(18));
            sc.setClipToPadding(false);
            sc.addView(list);
            listView = sc;
            settingsSv = sc;
            final ScrollBar sb2 = new ScrollBar(sc);
            sbHolder[0] = sb2;
            sc.getViewTreeObserver().addOnScrollChangedListener(sb2::bump);
        }
        col.addView(listView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        FrameLayout host = new FrameLayout(this);
        if (settingsBackdrop != null) {
            ImageView bg = new ImageView(this);
            bg.setImageBitmap(settingsBackdrop);
            bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
            host.addView(bg, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        View scrim = new View(this);
        scrim.setBackgroundColor(0x5C000000);
        host.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        GradientDrawable panelBody = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x2BFFFFFF, 0x1AFFFFFF});
        panelBody.setCornerRadius(0f);
        GradientDrawable panelEdge = new GradientDrawable();
        panelEdge.setShape(GradientDrawable.RECTANGLE);
        panelEdge.setColor(0x00000000);
        panelEdge.setCornerRadius(0f);

        final FrameLayout panel = new FrameLayout(this);
        panel.setBackground(panelBody);

        // 只裁底部两个圆角，防止列表溢出玻璃面板
        final float cornerPx = dp(30);
        ViewOutlineProvider bottomRounded = new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline o) {
                if (v.getWidth() <= 0 || v.getHeight() <= 0) return;
                android.graphics.Path path = new android.graphics.Path();
                path.addRoundRect(new RectF(0, 0, v.getWidth(), v.getHeight()),
                        new float[]{0, 0, 0, 0,
                                cornerPx, cornerPx, cornerPx, cornerPx},
                        android.graphics.Path.Direction.CW);
                if (path.isConvex()) o.setConvexPath(path);
            }
        };

        final FrameLayout content = new FrameLayout(this);
        content.setClipChildren(true);
        content.setClipToOutline(true);
        content.setOutlineProvider(bottomRounded);
        content.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        content.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (sbHolder[0] != null) content.addView(sbHolder[0], new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        panel.setClipChildren(true);
        panel.setClipToOutline(true);
        panel.setOutlineProvider(bottomRounded);
        panel.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        plp.bottomMargin = 0;
        host.addView(panel, plp);

        root.addView(host, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        settingsCache = host;
        settingsPanel = panel;

        enterSettingsAnim(host, panel);

        // 行错开淡入
        final ViewGroup rows = (listView instanceof ScrollView)
                ? (ViewGroup) ((ScrollView) listView).getChildAt(0)
                : (ViewGroup) listView;
        if (rows != null && !(listView instanceof ScalingList)) {
            for (int i = 0; i < rows.getChildCount(); i++) {
                final View c = rows.getChildAt(i);
                c.setAlpha(0f);
                c.setTranslationY(dp(16));
                c.setScaleX(0.96f);
                c.setScaleY(0.96f);
                c.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                        .setStartDelay(60L + i * 45L)
                        .setDuration(260)
                        .setInterpolator(new DecelerateInterpolator(1.8f))
                        .start();
            }
        }

        if (settingsScrollY > 0) {
            final int restore = settingsScrollY;
            if (settingsSl != null) {
                settingsSl.post(() -> {
                    settingsSl.offset = Math.max(0f, Math.min(settingsSl.maxOffset(), restore));
                    settingsSl.applyTransform();
                });
            } else if (settingsSv != null) {
                settingsSv.post(() -> settingsSv.scrollTo(0, restore));
            }
        }
    }

    void buildDevice() {
        nav = 13;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("设备与交互", "返回", this::buildSettings));
        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout list = column();
        list.addView(rowItem("切换屏幕形状", this::buildShape), lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(58), sdp(6)));
        list.addView(scaleRow(), lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(58), sdp(6)));
        sc.addView(list);
        col.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addIndicator(sc);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    View scaleRow() {
        LinearLayout r = row();
        r.setBackground(round(CARD, 20));
        r.setPadding(dp(14), 0, dp(8), 0);
        TextView t = tv("应用大小", 11.5f, TEXT, true);
        t.setSingleLine(true);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final float cur = prefs.getFloat("uiScale", 1f);
        final TextView val = tv(Math.round(cur * 100) + "%", 11, pal.primary, true);
        val.setGravity(Gravity.CENTER);
        val.setSingleLine(true);

        TextView minus = tv("\u2212", 15, TEXT, true);
        minus.setGravity(Gravity.CENTER);
        TextView plus = tv("+", 15, TEXT, true);
        plus.setGravity(Gravity.CENTER);

        tap(minus, () -> setScale(Math.max(0.75f, cur - 0.05f)));
        tap(plus, () -> setScale(Math.min(1.35f, cur + 0.05f)));

        r.addView(t);
        r.addView(minus, new LinearLayout.LayoutParams(dp(26), ViewGroup.LayoutParams.MATCH_PARENT));
        r.addView(val, new LinearLayout.LayoutParams(dp(42), ViewGroup.LayoutParams.MATCH_PARENT));
        r.addView(plus, new LinearLayout.LayoutParams(dp(26), ViewGroup.LayoutParams.MATCH_PARENT));
        return r;
    }

    void setScale(float v) {
        float cur = prefs.getFloat("uiScale", 1f);
        if (Math.abs(cur - v) < 0.001f) return;
        prefs.edit().putFloat("uiScale", v).apply();
        pendingNav = 13;
        recreate();
    }


    // ---------- 自定义字体 ----------
    Typeface customFace;

    String customFontPath() {
        String pth = prefs.getString("customFont", null);
        if (pth == null) return null;
        File f = new File(pth);
        return f.exists() ? pth : null;
    }

    String customFontName() {
        String pth = customFontPath();
        if (pth == null) return "使用内置 MiSans";
        return new File(pth).getName();
    }

    Typeface loadCustomFace() {
        String pth = customFontPath();
        if (pth == null) return null;
        if (customFace == null) {
            try {
                customFace = Typeface.createFromFile(pth);
            } catch (Throwable t) {
                customFace = null;
            }
        }
        return customFace;
    }

    java.util.List<File> scanFonts() {
        java.util.Map<String, File> uniq = new java.util.LinkedHashMap<>();
        // 1) 全局扫描：MediaStore 里所有 .ttf/.otf
        try {
            String[] proj = {android.provider.MediaStore.Files.FileColumns.DATA,
                    android.provider.MediaStore.Files.FileColumns.DISPLAY_NAME};
            String sel = android.provider.MediaStore.Files.FileColumns.DATA + " LIKE ? OR "
                    + android.provider.MediaStore.Files.FileColumns.DATA + " LIKE ?";
            android.database.Cursor cur = getContentResolver().query(
                    android.provider.MediaStore.Files.getContentUri("external"),
                    proj, sel, new String[]{"%.ttf", "%.otf"}, null);
            if (cur != null) {
                while (cur.moveToNext()) {
                    String path = cur.getString(0);
                    if (path == null) continue;
                    File f = new File(path);
                    if (f.isFile()) uniq.put(path, f);
                }
                cur.close();
            }
        } catch (Throwable ignored) {
        }
        // 2) 常见目录兜底
        java.util.List<File> dirs = new java.util.ArrayList<>();
        try {
            File ext = getExternalFilesDir(null);
            if (ext != null) dirs.add(new File(ext, "fonts"));
        } catch (Throwable ignored) {
        }
        dirs.add(new File("/sdcard/Download"));
        dirs.add(new File("/sdcard/Download/DSH-Go"));
        dirs.add(new File("/sdcard/Fonts"));
        dirs.add(new File("/sdcard/Documents"));
        for (File d : dirs) {
            File[] fs = d.listFiles();
            if (fs == null) continue;
            for (File f : fs) {
                String n = f.getName().toLowerCase();
                if (f.isFile() && (n.endsWith(".ttf") || n.endsWith(".otf"))) {
                    uniq.put(f.getAbsolutePath(), f);
                }
            }
        }
        return new java.util.ArrayList<>(uniq.values());
    }

    void applyCustomFont(File src) {
        try {
            File dst = new File(getFilesDir(), "custom_font" + (src.getName().endsWith(".otf") ? ".otf" : ".ttf"));
            java.io.FileInputStream in = new java.io.FileInputStream(src);
            java.io.FileOutputStream out = new java.io.FileOutputStream(dst);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            out.close();
            customFace = null;
            prefs.edit().putString("customFont", dst.getAbsolutePath()).apply();
            Toast.makeText(this, "已应用：" + src.getName(), Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, "失败：" + t.getClass().getSimpleName(), Toast.LENGTH_SHORT).show();
        }
    }

    void buildFontPicker() {
        nav = 23;
        if (android.os.Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE}, 77);
        }
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), sdp(10));
        col.addView(head("自定义字体", "返回", this::buildThemes));

        col.addView(tv("只显示 .ttf / .otf 文件", 8.5f, MUTED, false),
                lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));
        col.addView(tv("把字体放到 手机存储/Download 或 Android/data/"
                        + getPackageName() + "/files/fonts", 8, MUTED, false),
                lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 4));

        // 恢复默认
        View def = rowItem("使用内置 MiSans", IC_FONT, () -> {
            prefs.edit().remove("customFont").apply();
            customFace = null;
            Toast.makeText(this, "已恢复内置字体", Toast.LENGTH_SHORT).show();
            buildThemes();
        });
        add(col, def, sdp(50), 10);

        java.util.List<File> fonts = scanFonts();
        if (fonts.isEmpty()) {
            LinearLayout empty = column();
            empty.setBackground(round(CARD, 16));
            empty.setPadding(dp(14), dp(12), dp(14), dp(12));
            empty.addView(tv("没找到字体文件", 9.5f, TEXT, false));
            empty.addView(tv("按上面的路径放一个 .ttf 再进来", 8.5f, MUTED, false),
                    lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 3));
            add(col, empty, -1, 8);
        } else {
            for (final File f : fonts) {
                LinearLayout r = row();
                r.setBackground(rowCardBg());
                r.setPadding(dp(12), 0, dp(12), 0);
                LinearLayout t = column();
                t.addView(tv(f.getName(), 11.5f, TEXT, true));
                t.addView(tv(f.getParent().replace("/sdcard", "手机存储"), 8, MUTED, false),
                        lp(ViewGroup.LayoutParams.WRAP_CONTENT, -1, 2));
                r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
                tap(r, () -> {
                    applyCustomFont(f);
                    buildThemes();
                });
                pressFx(r);
                add(col, r, sdp(52), 6);
            }
        }

        bottomSafe(col);
        sv.addView(col);
        root.addView(sv);
        addIndicator(sv);
        glassifyIfDeepPage();
    }

    void buildThemes() {
        nav = 2;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(12), sidePad(), 0);
        col.addView(head("主题色", "返回", this::buildSettings));
        View topSpace = new View(this);
        col.addView(topSpace, new LinearLayout.LayoutParams(1, 0, 0.45f));
        PaletteView pv = new PaletteView();
        col.addView(pv, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(112), 0));

        LinearLayout fontRow = row();
        fontRow.setBackground(rowCardBg());
        fontRow.setPadding(dp(12), 0, dp(12), 0);
        fontRow.addView(new MiniIcon(IC_FONT), new LinearLayout.LayoutParams(sdp(20), sdp(20)));
        LinearLayout ftexts = column();
        ftexts.addView(tv("自定义字体", 12.5f, TEXT, true));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, -2, 1f);
        flp.leftMargin = dp(10);
        fontRow.addView(ftexts, flp);
        fontRow.addView(tv("\u203A", 16, 0x66FFFFFF, false));
        tap(fontRow, this::buildFontPicker);
        pressFx(fontRow);
        col.addView(fontRow, lp(ViewGroup.LayoutParams.MATCH_PARENT, sdp(50), 10));

        View bottomSpace = new View(this);
        col.addView(bottomSpace, new LinearLayout.LayoutParams(1, 0, 1.55f));
        root.addView(col);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    void buildAchievements() {
        nav = 15;
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), dp(10));
        col.addView(head("成就", "返回", this::buildSettings));

        int got = 0;
        for (String id : ACH_IDS) if (hasAch(id)) got++;
        TextView sum = tv("已解锁 " + got + " / " + ACH_IDS.length, 10, MUTED, false);
        col.addView(sum, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 12));

        for (int i = 0; i < ACH_IDS.length; i++) {
            boolean on = hasAch(ACH_IDS[i]);
            LinearLayout card = column();
            card.setPadding(dp(14), dp(10), dp(14), dp(10));
            card.setBackground(round(CARD, 18));

            LinearLayout top = row();
            TextView name = tv(ACH_NAMES[i], 12, on ? TEXT : 0xFF6E7480, true);
            TextView badge = tv(on ? "\u2713 已解锁" : "未解锁", on ? 10 : 9, on ? pal.primary : 0xFF4A4F5A, on);
            top.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(badge);
            TextView desc = tv(ACH_DESC[i], 9, on ? 0xFFBFC5D2 : 0xFF5A5F6A, false);
            desc.setLineSpacing(dp(1), 1f);
            String when = "";
            if (on) {
                long at = prefs.getLong("ach_" + ACH_IDS[i] + "_at", 0);
                if (at > 0) {
                    LocalDate ld = java.time.Instant.ofEpochMilli(at)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                    when = "解锁于 " + ld.getYear() + "." + ld.getMonthValue() + "." + ld.getDayOfMonth();
                }
            }
            TextView date = tv(when, 8.5f, 0xFF8A90A0, false);
            card.addView(top);
            card.addView(desc, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));
            if (on) card.addView(date, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));
            add(col, card, -1, 8);
        }

        TextView clear = tv("清除成就", 10, 0xFF8A90A0, false);
        clear.setGravity(Gravity.CENTER);
        clear.setPadding(0, dp(14), 0, dp(14));
        tap(clear, () -> {
            SharedPreferences.Editor ed = prefs.edit();
            for (String id : ACH_IDS) ed.remove("ach_" + id).remove("ach_" + id + "_at");
            ed.apply();
            buildAchievements();
        });
        col.addView(clear, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 18));

        sv.addView(col);
        root.addView(sv);
        addIndicator(sv);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    void buildLicenses() {
        nav = 14;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("开放源代码许可", "返回", this::buildAbout));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body = column();

        TextView t1 = tv("项目许可", 11, pal.primary, true);
        body.addView(t1, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        TextView mit = tv("3万天 · MIT License\n\n"
                + "Copyright (c) 2026 YukioZola\n\n"
                + "Permission is hereby granted, free of charge, to any person obtaining a copy "
                + "of this software and associated documentation files (the \"Software\"), to deal "
                + "in the Software without restriction, including without limitation the rights "
                + "to use, copy, modify, merge, publish, distribute, sublicense, and/or sell "
                + "copies of the Software, and to permit persons to whom the Software is "
                + "furnished to do so, subject to the following conditions:\n\n"
                + "The above copyright notice and this permission notice shall be included in all "
                + "copies or substantial portions of the Software.\n\n"
                + "THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR "
                + "IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, "
                + "FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE "
                + "AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER "
                + "LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, "
                + "OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE "
                + "SOFTWARE.", 8.5f, 0xFFBFC5D2, false);
        mit.setLineSpacing(dp(2), 1f);
        body.addView(mit, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));

        TextView t2 = tv("第三方组件", 11, pal.primary, true);
        body.addView(t2, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 14));
        TextView third = tv("本应用不捆绑任何第三方库，界面全部基于 Android 平台原生 API 绘制。\n\n"
                + "Android 平台组件\nApache License 2.0\n© The Android Open Source Project\n\n"
                + "「历史上的今天」数据\n来自开源项目 60s（github.com/vikiboss/60s），按其仓库许可使用。\n\n"
                + "MiSans 字体\n© 小米科技，遵循 MiSans 字体知识产权许可协议，\n可免费用于商业用途，已按 GB2312 一级字集裁剪后内置。\n"
                + "来源：hyperos.mi.com/font\n\n"
                + "完整源码与许可文件：\ngithub.com/chen1ncx/ThirtyThousandDays", 8.5f, 0xFFBFC5D2, false);
        third.setLineSpacing(dp(2), 1f);
        body.addView(third, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));
        body.addView(new View(this), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(16), 0));

        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addIndicator(sv);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    void buildCalendar() {
        nav = 9;
        root.removeAllViews();
        final int nowYear = LocalDate.now().getYear();
        final int nowMonth = LocalDate.now().getMonthValue();
        final int[] ym = {nowYear, nowMonth};

        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("日历", "返回", this::buildMain));

        LinearLayout monthRow = row();
        TextView prev = tv("\u2039", 16, pal.primary, true);
        prev.setPadding(dp(10), 0, dp(10), 0);
        TextView next = tv("\u203a", 16, pal.primary, true);
        next.setPadding(dp(10), 0, dp(10), 0);
        final TextView label = tv(ym[0] + " 年 " + ym[1] + " 月", 12, TEXT, true);
        label.setGravity(Gravity.CENTER);
        label.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        monthRow.addView(prev);
        monthRow.addView(label);
        monthRow.addView(next);

        LinearLayout weekRow = row();
        String[] wd = {"日", "一", "二", "三", "四", "五", "六"};
        for (String w : wd) {
            TextView t = tv(w, 8, MUTED, false);
            t.setGravity(Gravity.CENTER);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            weekRow.addView(t);
        }

        final CalendarGrid grid = new CalendarGrid((y, m, d) -> buildHistory(LocalDate.of(y, m, d)));
        grid.setMonth(ym[0], ym[1]);
        grid.setMarked(diaryDays(ym[0], ym[1]));
        tap(prev, () -> {
            ym[1]--;
            if (ym[1] == 0) { ym[1] = 12; ym[0]--; }
            label.setText(ym[0] + " 年 " + ym[1] + " 月");
            grid.setMonth(ym[0], ym[1]);
            grid.setMarked(diaryDays(ym[0], ym[1]));
        });
        tap(next, () -> {
            ym[1]++;
            if (ym[1] == 13) { ym[1] = 1; ym[0]++; }
            label.setText(ym[0] + " 年 " + ym[1] + " 月");
            grid.setMonth(ym[0], ym[1]);
            grid.setMarked(diaryDays(ym[0], ym[1]));
        });

        col.addView(monthRow, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(28), 8));
        col.addView(weekRow, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(16), 2));
        col.addView(grid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    interface DayPick {
        void onPick(int year, int month, int day);
    }

    class CalendarGrid extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final DayPick dayPick;
        java.util.Set<Integer> marked = new java.util.HashSet<>();
        int year, month;

        CalendarGrid(DayPick pick) {
            super(MainActivity.this);
            dayPick = pick;
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }

        void setMonth(int y, int m) {
            year = y;
            month = m;
            invalidate();
        }

        void setMarked(java.util.Set<Integer> marks) {
            marked = marks;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            LocalDate first = LocalDate.of(year, month, 1);
            int shift = first.getDayOfWeek().getValue() % 7;
            int days = first.lengthOfMonth();
            float cw = getWidth() / 7f;
            float rh = Math.min(cw, getHeight() / 6f);
            float top = (getHeight() - rh * 6) / 2f;
            LocalDate today = LocalDate.now();
            float ts = Math.min(sp(10), rh * 0.62f);
            p.setTextSize(ts);
            for (int d = 1; d <= days; d++) {
                int idx = shift + d - 1;
                int r = idx / 7;
                int ci = idx % 7;
                float cx = (ci + 0.5f) * cw;
                float cy = top + (r + 0.5f) * rh;
                boolean isToday = today.getYear() == year && today.getMonthValue() == month
                        && today.getDayOfMonth() == d;
                if (isToday) {
                    p.setColor(pal.primary);
                    c.drawCircle(cx, cy, rh * 0.40f, p);
                }
                p.setColor(isToday ? ON_PRIMARY : (ci == 0 || ci == 6 ? 0xFF8C909C : TEXT));
                c.drawText(String.valueOf(d), cx, cy + ts * 0.36f, p);
                if (marked.contains(d)) {
                    float dotY = cy - rh * 0.29f;
                    float dotR = Math.max(dp(1.2f), rh * 0.07f);
                    p.setColor(isToday ? 0xFFFFFFFF : pal.primary);
                    c.drawCircle(cx, dotY, dotR, p);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP && dayPick != null) {
                LocalDate first = LocalDate.of(year, month, 1);
                int shift = first.getDayOfWeek().getValue() % 7;
                float cw = getWidth() / 7f;
                float rh = Math.min(cw, getHeight() / 6f);
                float top = (getHeight() - rh * 6) / 2f;
                int ci = (int) (e.getX() / cw);
                int r = (int) ((e.getY() - top) / rh);
                int d = r * 7 + ci - shift + 1;
                if (d >= 1 && d <= first.lengthOfMonth()) dayPick.onPick(year, month, d);
            }
            return true;
        }
    }

    void buildHistory(final LocalDate date) {
        nav = 10;
        root.removeAllViews();
        final int month = date.getMonthValue();
        final int day = date.getDayOfMonth();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head(month + " 月 " + day + " 日", "返回", this::buildCalendar));

        LinearLayout journal = column();
        journal.setPadding(dp(12), dp(9), dp(12), dp(10));
        journal.setBackground(round(CARD, 14));
        TextView jTitle = tv("今日日记", 8.5f, MUTED, false);
        journal.addView(jTitle);
        String jt = diaryOf(date);
        if (jt.isEmpty()) {
            TextView add = tv("写一写今日小日记，记录一下今天的日常", 9.5f, pal.primary, true);
            add.setPadding(0, dp(4), 0, 0);
            journal.addView(add);
        } else {
            TextView body = tv(jt, 9.5f, TEXT, false);
            body.setMaxLines(4);
            body.setPadding(0, dp(4), 0, 0);
            journal.addView(body);
        }
        tap(journal, () -> {
            nav = 12;
            buildDiaryEdit(date);
        });
        col.addView(journal, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));

        unlockAch("dig");
        TextView kicker = tv("历史上的今天", 8.5f, MUTED, false);
        col.addView(kicker, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));

        final LinearLayout box = column();
        final TextView status = tv("加载中…", 10, MUTED, false);
        status.setGravity(Gravity.CENTER);
        box.addView(status, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 16));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addIndicator(sv);

        final String md = String.format("%02d-%02d", month, day);
        new Thread(() -> {
            String err = null;
            JSONArray items = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(
                        "https://60s.viki.moe/v2/today_in_history?date=" + md).openConnection();
                c.setRequestProperty("User-Agent", "3wantian");
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                int code = c.getResponseCode();
                if (code != 200) throw new Exception("HTTP " + code);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                try (InputStream in = c.getInputStream()) {
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                }
                JSONObject o = new JSONObject(bo.toString("UTF-8"));
                items = o.optJSONObject("data") != null ? o.getJSONObject("data").optJSONArray("items") : null;
            } catch (Exception e) {
                err = e.getClass().getSimpleName();
            }
            final String ferr = err;
            final JSONArray fitems = items;
            runOnUiThread(() -> {
                box.removeAllViews();
                if (ferr != null || fitems == null || fitems.length() == 0) {
                    TextView t = tv(ferr != null ? "获取失败：" + ferr : "这一天暂无收录", 10, MUTED, false);
                    t.setGravity(Gravity.CENTER);
                    box.addView(t, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 30));
                    return;
                }
                for (int i = 0; i < fitems.length(); i++) {
                    JSONObject it = fitems.optJSONObject(i);
                    if (it == null) continue;
                    LinearLayout card = column();
                    card.setPadding(dp(11), dp(8), dp(11), dp(9));
                    card.setBackground(round(CARD, 14));
                    card.addView(tv(it.optString("year") + " 年", 8, pal.primary, true));
                    card.addView(tv(it.optString("title"), 10.5f, TEXT, true),
                            lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 2));
                    box.addView(card, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));
                }
            });
        }).start();
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    void buildCountdownAdd() {
        nav = 11;
        final LocalDate today = LocalDate.now();
        final LocalDate[] sel = {today.plusDays(1)};
        final int[] ym = {sel[0].getYear(), sel[0].getMonthValue()};

        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("新倒数日", "返回", this::buildMain));

        final EditText et = new EditText(this);
        et.setHint("名称（可不填）");
        et.setSingleLine(true);
        et.setTextSize(10 * typeScale());
        et.setTypeface(uiTypeface(false));
        et.setTextColor(TEXT);
        et.setHintTextColor(MUTED);
        et.setBackground(round(CARD, 14));
        et.setPadding(dp(12), dp(5), dp(12), dp(5));
        col.addView(et, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(34), 8));

        LinearLayout monthRow = row();
        TextView prev = tv("\u2039", 16, pal.primary, true);
        prev.setPadding(dp(10), 0, dp(10), 0);
        TextView next = tv("\u203a", 16, pal.primary, true);
        next.setPadding(dp(10), 0, dp(10), 0);
        final TextView label = tv(ym[0] + " 年 " + ym[1] + " 月", 11, TEXT, true);
        label.setGravity(Gravity.CENTER);
        label.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        monthRow.addView(prev);
        monthRow.addView(label);
        monthRow.addView(next);

        LinearLayout weekRow = row();
        for (String w : new String[]{"日", "一", "二", "三", "四", "五", "六"}) {
            TextView t = tv(w, 7.5f, MUTED, false);
            t.setGravity(Gravity.CENTER);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            weekRow.addView(t);
        }

        final TextView picked = tv(formatSelected(sel[0]), 9, pal.primary, true);
        picked.setGravity(Gravity.CENTER);

        final CalendarGrid[] gridRef = new CalendarGrid[1];
        CalendarGrid grid = new CalendarGrid((y, m, d) -> {
            sel[0] = LocalDate.of(y, m, d);
            picked.setText(formatSelected(sel[0]));
            java.util.Set<Integer> one = new java.util.HashSet<>();
            one.add(d);
            if (gridRef[0] != null) gridRef[0].setMarked(one);
        });
        gridRef[0] = grid;
        grid.setMonth(ym[0], ym[1]);
        java.util.Set<Integer> init = new java.util.HashSet<>();
        init.add(sel[0].getDayOfMonth());
        grid.setMarked(init);

        tap(prev, () -> {
            ym[1]--;
            if (ym[1] == 0) { ym[1] = 12; ym[0]--; }
            label.setText(ym[0] + " 年 " + ym[1] + " 月");
            grid.setMonth(ym[0], ym[1]);
        });
        tap(next, () -> {
            ym[1]++;
            if (ym[1] == 13) { ym[1] = 1; ym[0]++; }
            label.setText(ym[0] + " 年 " + ym[1] + " 月");
            grid.setMonth(ym[0], ym[1]);
        });

        TextView save = tv("添加", 11, ON_PRIMARY, true);
        save.setGravity(Gravity.CENTER);
        save.setBackground(round(pal.primary, 100));
        tap(save, () -> {
            String name = et.getText().toString().trim();
            if (name.isEmpty()) name = "倒数日";
            JSONArray a = countdowns();
            try {
                JSONObject o = new JSONObject();
                o.put("name", name);
                o.put("date", sel[0].toString());
                a.put(o);
                saveCountdowns(a);
                if (a.length() == 1) unlockAch("countdown");
            } catch (Exception ignored) {
            }
            hideKeyboard();
            buildMain();
        });

        col.addView(monthRow, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(26), 8));
        col.addView(weekRow, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(14), 2));
        col.addView(grid, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(150), 4));
        col.addView(picked, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 4));
        col.addView(save, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(34), 8));
        bottomSafe(col);

        ScrollView pageScroll = new ScrollView(this);
        pageScroll.setVerticalScrollBarEnabled(false);
        pageScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        pageScroll.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(pageScroll);
        addIndicator(pageScroll);
        if (nav != 0 && nav != 1) glassifyIfDeepPage();
    }

    String formatSelected(LocalDate d) {
        return "已选 " + d.getYear() + "-" + String.format("%02d", d.getMonthValue())
                + "-" + String.format("%02d", d.getDayOfMonth());
    }

    void buildDiaryEdit(final LocalDate day) {
        nav = 12;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head(day.getMonthValue() + " 月 " + day.getDayOfMonth() + " 日", "返回", () -> buildHistory(day)));

        final boolean past = day.isBefore(LocalDate.now());
        final EditText et = new EditText(this);
        et.setText(diaryOf(day));
        et.setHint(past ? "这一天没有留下日记" : "今天发生了什么？");
        if (past) {
            et.setEnabled(false);
            et.setFocusable(false);
            et.setLongClickable(false);
        }
        et.setHintTextColor(MUTED);
        et.setTextColor(TEXT);
        et.setTextSize(11);
        et.setGravity(Gravity.TOP);
        et.setBackground(round(CARD, 14));
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        col.addView(et, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout rowBtns = row();
        TextView save = tv("保存", 12, ON_PRIMARY, true);
        save.setGravity(Gravity.CENTER);
        save.setBackground(round(pal.primary, 100));
        tap(save, () -> {
            String txt = et.getText().toString().trim();
            if (txt.isEmpty()) {
                prefs.edit().remove(diaryKey(day)).apply();
            } else {
                prefs.edit().putString(diaryKey(day), txt).apply();
                unlockAch("diary");
            }
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(et.getWindowToken(), 0);
            buildMain();
        });
        if (past) {
            TextView tip = tv("过去的日记只能查看，不能修改", 8.5f, MUTED, false);
            tip.setGravity(Gravity.CENTER);
            rowBtns.addView(tip, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));
        } else {
            rowBtns.addView(save, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));
        }
        col.addView(rowBtns, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    static final String SB_URL = "https://yrdtlpipkovetiugjjjz.supabase.co";
    static final String SB_KEY = "sb_publishable_O6vQ7ucbpxZKBYd4hBknpA_FQE5Vyjl";

    int bottleMode = 1;
    int bottleScroll = -1;

    String deviceId() {
        String id = prefs.getString("deviceId", null);
        if (id == null) {
            id = java.util.UUID.randomUUID().toString();
            prefs.edit().putString("deviceId", id).apply();
        }
        return id;
    }

    String sbCall(String path, String body) throws Exception {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(SB_URL + path).openConnection();
        c.setRequestProperty("apikey", SB_KEY);
        c.setRequestProperty("Authorization", "Bearer " + SB_KEY);
        c.setRequestProperty("Content-Type", "application/json");
        c.setConnectTimeout(12000);
        c.setReadTimeout(15000);
        if (body != null) {
            c.setRequestMethod("POST");
            c.setRequestProperty("Prefer",
                    path.contains("/rpc/") ? "return=representation" : "return=minimal");
            c.setDoOutput(true);
            c.getOutputStream().write(body.getBytes("UTF-8"));
        }
        int code = c.getResponseCode();
        java.io.InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        }
        String txt = bo.toString("UTF-8");
        if (code >= 400) throw new Exception("HTTP " + code + " " + txt);
        return txt;
    }

    String describeNetError(Exception e) {
        String name = e.getClass().getSimpleName();
        String msg = e.getMessage() == null ? "" : e.getMessage();
        if (msg.startsWith("HTTP 5")) return "服务器出错了（" + msg.replace("HTTP ", "HTTP ") + "）";
        if (msg.startsWith("HTTP 4")) return "请求被拒绝（" + msg + "）";
        if (e instanceof java.net.UnknownHostException) return "网络不可用：无法解析域名";
        if (e instanceof java.net.SocketTimeoutException) return "网络超时";
        if (e instanceof java.net.ConnectException) return "网络连接失败";
        if (e instanceof java.io.IOException) return "网络读取失败";
        return name + (msg.isEmpty() ? "" : "：" + msg);
    }

    JSONArray bottleList(String key) {
        try {
            return new JSONArray(prefs.getString(key, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    void bottlePut(String key, JSONArray a) {
        prefs.edit().putString(key, a.toString()).apply();
    }

    class BottleIcon extends View {
        final android.graphics.Bitmap src;
        android.graphics.Bitmap scaled;
        int scaledW, scaledH;
        final Paint bp = new Paint();

        BottleIcon() {
            super(MainActivity.this);
            src = android.graphics.BitmapFactory.decodeResource(getResources(), R.drawable.bottle);
            bp.setFilterBitmap(true);
            bp.setAntiAlias(true);
        }

        @Override
        protected void onDraw(Canvas c) {
            if (src == null) return;
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            if (scaled == null || scaledW != w || scaledH != h) {
                float s = Math.min(w, h) / (float) Math.max(src.getWidth(), src.getHeight());
                int tw = Math.max(1, Math.round(src.getWidth() * s));
                int th = Math.max(1, Math.round(src.getHeight() * s));
                scaled = android.graphics.Bitmap.createScaledBitmap(src, tw, th, true);
                scaledW = w;
                scaledH = h;
            }
            c.drawBitmap(scaled, (w - scaled.getWidth()) / 2f, (h - scaled.getHeight()) / 2f, bp);
        }
    }


    // ---------- 日程 ----------
    JSONArray scheduleItems() {
        try {
            return new JSONArray(prefs.getString("schedule", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    void saveSchedule(JSONArray a) {
        prefs.edit().putString("schedule", a.toString()).apply();
    }

    String scheduleLabel() {
        JSONArray a = scheduleItems();
        String today = LocalDate.now().toString();
        int n = 0;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && today.equals(o.optString("date"))) n++;
        }
        return n == 0 ? "今天无安排" : "今天 " + n + " 项";
    }

    void buildSchedule() {
        nav = 24;
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("日程", "返回", this::buildMain));

        String today = LocalDate.now().toString();
        JSONArray a = scheduleItems();
        java.util.List<JSONObject> todays = new java.util.ArrayList<>();
        java.util.List<JSONObject> others = new java.util.ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            if (today.equals(o.optString("date"))) todays.add(o);
            else others.add(o);
        }
        java.util.Collections.sort(todays, (x, y) ->
                x.optString("time").compareTo(y.optString("time")));

        col.addView(tv("今天", 9, pal.primary, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        if (todays.isEmpty()) {
            col.addView(tv("还没有安排", 9.5f, MUTED, false), lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 4));
        } else {
            for (JSONObject o : todays) add(col, scheduleRow(o), sdp(46), 5);
        }

        if (!others.isEmpty()) {
            col.addView(tv("以后", 9, MUTED, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 12));
            for (JSONObject o : others) add(col, scheduleRow(o), sdp(46), 5);
        }

        TextView addBtn = tv("添加日程", 10, ON_PRIMARY, true);
        addBtn.setGravity(Gravity.CENTER);
        addBtn.setBackground(round(pal.primary, 100));
        tap(addBtn, this::buildScheduleAdd);
        add(col, addBtn, sdp(36), 14);

        bottomSafe(col);
        sv.addView(col);
        root.addView(sv);
        addIndicator(sv);
        glassifyIfDeepPage();
    }

    LinearLayout scheduleRow(final JSONObject o) {
        LinearLayout r = row();
        r.setBackground(rowCardBg());
        r.setPadding(dp(12), 0, dp(12), 0);
        TextView time = tv(o.optString("time"), 11, pal.primary, true);
        r.addView(time, new LinearLayout.LayoutParams(sdp(46), -2));
        LinearLayout t = column();
        t.addView(tv(o.optString("title"), 11, TEXT, false));
        String date = o.optString("date");
        if (!date.equals(LocalDate.now().toString())) {
            t.addView(tv(date, 8, MUTED, false), lp(ViewGroup.LayoutParams.WRAP_CONTENT, -1, 1));
        }
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView del = tv("\u00d7", 13, MUTED, true);
        del.setPadding(dp(6), 0, dp(6), 0);
        tap(del, () -> {
            JSONArray a = scheduleItems();
            JSONArray out = new JSONArray();
            String key = o.optString("date") + o.optString("time") + o.optString("title");
            for (int i = 0; i < a.length(); i++) {
                JSONObject x = a.optJSONObject(i);
                if (x == null) continue;
                String k2 = x.optString("date") + x.optString("time") + x.optString("title");
                if (!k2.equals(key)) out.put(x);
            }
            saveSchedule(out);
            buildSchedule();
        });
        r.addView(del);
        return r;
    }

    void buildScheduleAdd() {
        nav = 25;
        final LocalDate[] day = {LocalDate.now()};
        final int[] hm = {9, 0};

        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("新日程", "返回", this::buildSchedule));

        final EditText et = new EditText(this);
        et.setHint("做什么");
        et.setSingleLine(true);
        et.setTextSize(10 * typeScale());
        et.setTypeface(uiTypeface(false));
        et.setTextColor(TEXT);
        et.setHintTextColor(MUTED);
        et.setBackground(round(CARD, 14));
        et.setPadding(dp(12), dp(5), dp(12), dp(5));
        col.addView(et, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(34), 8));

        final TextView hourTv = tv(String.format("%02d", hm[0]), 20, TEXT, true);
        final TextView minTv = tv(String.format("%02d", hm[1]), 20, TEXT, true);
        LinearLayout timeRow = row();
        timeRow.setGravity(Gravity.CENTER);
        timeRow.addView(pickerRow("时", hourTv,
                () -> { hm[0] = (hm[0] + 23) % 24; hourTv.setText(String.format("%02d", hm[0])); },
                () -> { hm[0] = (hm[0] + 1) % 24; hourTv.setText(String.format("%02d", hm[0])); }),
                new LinearLayout.LayoutParams(0, dp(46), 1f));
        TextView colon = tv(":", 18, MUTED, true);
        colon.setPadding(dp(4), 0, dp(4), 0);
        timeRow.addView(colon);
        timeRow.addView(pickerRow("分", minTv,
                () -> { hm[1] = (hm[1] + 55) % 60; minTv.setText(String.format("%02d", hm[1])); },
                () -> { hm[1] = (hm[1] + 5) % 60; minTv.setText(String.format("%02d", hm[1])); }),
                new LinearLayout.LayoutParams(0, dp(46), 1f));
        add(col, timeRow, -1, 12);

        // 日期：日历选择（可选未来）
        final int[] ymSel = {day[0].getYear(), day[0].getMonthValue()};
        LinearLayout monthRow = row();
        TextView prevM = tv("\u2039", 15, pal.primary, true);
        prevM.setPadding(dp(10), 0, dp(10), 0);
        TextView nextM = tv("\u203a", 15, pal.primary, true);
        nextM.setPadding(dp(10), 0, dp(10), 0);
        final TextView monthLabel = tv(ymSel[0] + " 年 " + ymSel[1] + " 月", 10.5f, TEXT, true);
        monthLabel.setGravity(Gravity.CENTER);
        monthLabel.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        monthRow.addView(prevM);
        monthRow.addView(monthLabel);
        monthRow.addView(nextM);

        LinearLayout weekRow = row();
        for (String w : new String[]{"日", "一", "二", "三", "四", "五", "六"}) {
            TextView t = tv(w, 7.5f, MUTED, false);
            t.setGravity(Gravity.CENTER);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            weekRow.addView(t);
        }

        final TextView dateTv = tv("已选 " + day[0], 9, pal.primary, true);
        dateTv.setGravity(Gravity.CENTER);

        final CalendarGrid[] gRef = new CalendarGrid[1];
        CalendarGrid cal = new CalendarGrid((y, m, d) -> {
            day[0] = LocalDate.of(y, m, d);
            dateTv.setText("已选 " + day[0]);
            java.util.Set<Integer> one = new java.util.HashSet<>();
            one.add(d);
            if (gRef[0] != null) gRef[0].setMarked(one);
        });
        gRef[0] = cal;
        cal.setMonth(ymSel[0], ymSel[1]);
        java.util.Set<Integer> initMark = new java.util.HashSet<>();
        initMark.add(day[0].getDayOfMonth());
        cal.setMarked(initMark);

        tap(prevM, () -> {
            ymSel[1]--;
            if (ymSel[1] == 0) { ymSel[1] = 12; ymSel[0]--; }
            monthLabel.setText(ymSel[0] + " 年 " + ymSel[1] + " 月");
            cal.setMonth(ymSel[0], ymSel[1]);
        });
        tap(nextM, () -> {
            ymSel[1]++;
            if (ymSel[1] == 13) { ymSel[1] = 1; ymSel[0]++; }
            monthLabel.setText(ymSel[0] + " 年 " + ymSel[1] + " 月");
            cal.setMonth(ymSel[0], ymSel[1]);
        });

        col.addView(monthRow, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(24), 10));
        col.addView(weekRow, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(14), 2));
        col.addView(cal, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(140), 2));
        col.addView(dateTv, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 4));

        TextView save = tv("添加", 10.5f, ON_PRIMARY, true);
        save.setGravity(Gravity.CENTER);
        save.setBackground(round(pal.primary, 100));
        tap(save, () -> {
            String title = et.getText().toString().trim();
            if (title.isEmpty()) title = "日程";
            JSONArray arr = scheduleItems();
            try {
                JSONObject o = new JSONObject();
                o.put("title", title);
                o.put("date", day[0].toString());
                o.put("time", String.format("%02d:%02d", hm[0], hm[1]));
                arr.put(o);
                saveSchedule(arr);
            } catch (Exception ignored) {
            }
            hideKeyboard();
            buildSchedule();
        });
        add(col, save, sdp(34), 12);

        bottomSafe(col);
        sv.addView(col);
        root.addView(sv);
        addIndicator(sv);
        glassifyIfDeepPage();
    }

    void buildBottle() {
        nav = 17;
        prefs.edit().putBoolean("bottleUnread", false).apply();
        root.removeAllViews();
        final ScalingList slv = roundScreen ? new ScalingList(dp(10)) : null;

        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("漂流瓶", "返回", this::buildMain));

        final ViewGroup body = slv != null ? slv : column();
        checkBottomsBack();

        LinearLayout writeCard = column();
        writeCard.setBackground(round(CARD, 18));
        writeCard.setPadding(dp(14), dp(12), dp(14), dp(12));

        final EditText nameEt = new EditText(this);
        nameEt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10 * typeScale());
        nameEt.setTypeface(uiTypeface(true));
        nameEt.setTextColor(TEXT);
        nameEt.setHintTextColor(MUTED);
        nameEt.setHint("给瓶子起个名字");
        nameEt.setSingleLine(true);
        nameEt.setBackground(round(CARD_SOFT, 100));
        nameEt.setPadding(dp(12), dp(4), dp(12), dp(4));
        nameEt.setIncludeFontPadding(false);

        final EditText et = new EditText(this);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10 * typeScale());
        et.setTypeface(uiTypeface(false));
        et.setTextColor(TEXT);
        et.setHintTextColor(MUTED);
        et.setHint("写给未来的自己");
        et.setBackground(null);
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setIncludeFontPadding(false);

        TextView send = tv("封进瓶子", 10.5f, ON_PRIMARY, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(round(pal.primary, 100));
        tap(send, () -> {
            String txt = et.getText().toString().trim();
            if (txt.isEmpty()) {
                Toast.makeText(this, "写点什么再封", Toast.LENGTH_SHORT).show();
                return;
            }
            if (txt.length() > 200) {
                Toast.makeText(this, "最多 200 字", Toast.LENGTH_SHORT).show();
                return;
            }
            showSoloDates(txt, nameEt.getText().toString().trim(), et, nameEt);
        });
        LinearLayout nameWrap = row();
        nameWrap.addView(nameEt, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(28)));
        writeCard.addView(nameWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, -1));
        writeCard.post(() -> {
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams) nameWrap.getLayoutParams();
            mlp.topMargin = dp(2);
            nameWrap.setLayoutParams(mlp);
        });
        writeCard.addView(et, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
        writeCard.addView(send, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(32), 8));
        add(body, writeCard, -1, 8);

        add(body, tv("我的瓶子", 9, MUTED, false), -1, 10);
        JSONArray mine = bottleList("soloBottles");
        if (mine.length() == 0) {
            LinearLayout empty = column();
            empty.setBackground(round(CARD, 16));
            empty.setPadding(dp(14), dp(12), dp(14), dp(12));
            empty.addView(tv("还没有瓶子，写一个扔进海里吧", 9, MUTED, false));
            add(body, empty, -1, 6);
        } else {
            LocalDate today = LocalDate.now();
            for (int i = mine.length() - 1; i >= 0; i--) {
                JSONObject o = mine.optJSONObject(i);
                if (o == null) continue;
                LinearLayout card = column();
                card.setBackground(round(CARD, 16));
                card.setPadding(dp(14), dp(10), dp(14), dp(10));
                String due = o.optString("due", "");
                boolean back = due.isEmpty() || due.compareTo(today.toString()) <= 0;
                String nm = o.optString("name", "");
                if (!nm.isEmpty()) {
                    card.addView(tv(nm, 10, TEXT, true));
                }
                if (back) {
                    card.addView(tv(o.optString("text"), 9.5f, TEXT, false));
                    card.addView(tv(due + " 漂回", 8, pal.primary, false),
                            lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 4));
                } else {
                    long d;
                    try {
                        d = java.time.temporal.ChronoUnit.DAYS.between(today, LocalDate.parse(due));
                    } catch (Exception e) {
                        d = 0;
                    }
                    TextView wait = tv("未飘回 · 还有 " + Math.max(1, d) + " 天", 9, MUTED, false);
                    wait.setGravity(Gravity.CENTER);
                    card.addView(wait, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 2));
                }
                add(body, card, -1, 6);
            }
        }

        if (slv != null) {
            col.addView(slv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            root.addView(col);
            final ScrollBar sb = new ScrollBar(slv);
            slv.indicator = sb;
            root.addView(sb, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            ScrollView sv = new ScrollView(this);
            sv.setVerticalScrollBarEnabled(false);
            sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
            bottomSafe((LinearLayout) body);
            sv.addView(body, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            root.addView(col);
            addIndicator(sv);
        }
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    void showSoloDates(final String txt, final String name, final EditText et, final EditText nameEt) {
        final FrameLayout host = new FrameLayout(this);
        host.setBackgroundColor(0x99000000);
        host.setClickable(true);
        tap(host, () -> root.removeView(host));

        LinearLayout card = column();
        card.setBackground(round(CARD, 22));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setClickable(true);

        card.addView(tv("多久后漂回？", 11, TEXT, true));
        card.addView(tv("到期后会出现在「我的瓶子」里", 8.5f, MUTED, false),
                lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 3));

        final String[] labels = {"7 天", "30 天", "3 个月", "1 年"};
        final int[] days = {7, 30, 90, 365};
        for (int r = 0; r < 2; r++) {
            LinearLayout row = row();
            for (int c = 0; c < 2; c++) {
                final int i = r * 2 + c;
                final int d = days[i];
                TextView chip = tv(labels[i], 9.5f, TEXT, false);
                chip.setGravity(Gravity.CENTER);
                chip.setBackground(round(CARD_SOFT, 100));
                tap(chip, () -> {
                    saveSoloBottle(txt, name, d);
                    et.setText("");
                    nameEt.setText("");
                    root.removeView(host);
                    Toast.makeText(this, "已封好，" + d + " 天后漂回", Toast.LENGTH_SHORT).show();
                    buildBottle();
                });
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(32), 1f);
                if (c > 0) clp.leftMargin = dp(8);
                row.addView(chip, clp);
            }
            card.addView(row, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, r == 0 ? 10 : 8));
        }

        LinearLayout custom = row();
        final EditText num = new EditText(this);
        num.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f * typeScale());
        num.setTypeface(uiTypeface(false));
        num.setTextColor(TEXT);
        num.setHintTextColor(MUTED);
        num.setHint("自定义天数");
        num.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        num.setBackground(round(CARD_SOFT, 100));
        num.setPadding(dp(10), 0, dp(10), 0);
        num.setIncludeFontPadding(false);
        custom.addView(num, new LinearLayout.LayoutParams(0, dp(32), 1f));
        TextView ok = tv("确定", 9.5f, ON_PRIMARY, true);
        ok.setGravity(Gravity.CENTER);
        ok.setBackground(round(pal.primary, 100));
        LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(dp(54), dp(32));
        okLp.leftMargin = dp(8);
        tap(ok, () -> {
            int d;
            try {
                d = Integer.parseInt(num.getText().toString().trim());
            } catch (Exception e) {
                d = 0;
            }
            if (d < 1 || d > 3650) {
                Toast.makeText(this, "填 1 到 3650 天", Toast.LENGTH_SHORT).show();
                return;
            }
            saveSoloBottle(txt, name, d);
            et.setText("");
            nameEt.setText("");
            root.removeView(host);
            Toast.makeText(this, "已封好，" + d + " 天后漂回", Toast.LENGTH_SHORT).show();
            buildBottle();
        });
        custom.addView(ok, okLp);
        card.addView(custom, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 10));

        TextView cancel = tv("取消", 9.5f, MUTED, false);
        cancel.setGravity(Gravity.CENTER);
        tap(cancel, () -> root.removeView(host));
        card.addView(cancel, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(28), 10));

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.gravity = Gravity.BOTTOM;
        cardLp.leftMargin = dp(10);
        cardLp.rightMargin = dp(10);
        cardLp.bottomMargin = dp(10);
        host.addView(card, cardLp);
        root.addView(host, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }


    static final String BOTTLE_CHANNEL = "bottle_back";

    void notifyBottleBack(String name, String text) {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                if (nm.getNotificationChannel(BOTTLE_CHANNEL) == null) {
                    android.app.NotificationChannel ch = new android.app.NotificationChannel(
                            BOTTLE_CHANNEL, "漂流瓶", android.app.NotificationManager.IMPORTANCE_DEFAULT);
                    ch.setDescription("漂流瓶漂回来时提醒");
                    nm.createNotificationChannel(ch);
                }
            }
            android.app.Notification.Builder b = (android.os.Build.VERSION.SDK_INT >= 26)
                    ? new android.app.Notification.Builder(this, BOTTLE_CHANNEL)
                    : new android.app.Notification.Builder(this);

            String title = name == null || name.isEmpty() ? "漂流瓶漂回来了" : "「" + name + "」漂回来了";
            String body = text == null ? "" : text;
            if (body.length() > 40) body = body.substring(0, 40) + "…";

            b.setSmallIcon(android.R.drawable.ic_dialog_email)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new android.app.Notification.BigTextStyle().bigText(body))
                    .setAutoCancel(true)
                    .setShowWhen(true);

            android.content.Intent it = new android.content.Intent(this, MainActivity.class);
            it.setFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
            b.setContentIntent(android.app.PendingIntent.getActivity(
                    this, 0, it, android.app.PendingIntent.FLAG_UPDATE_CURRENT));

            nm.notify(2000 + (int) (System.currentTimeMillis() % 1000), b.build());
        } catch (Throwable ignored) {
        }
    }

    void checkBottomsBack() {
        JSONArray a = bottleList("soloBottles");
        boolean changed = false;
        String today = LocalDate.now().toString();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            if (o.optBoolean("seen", false)) continue;
            String due = o.optString("due", "");
            if (due.isEmpty() || due.compareTo(today) > 0) continue;
            try {
                o.put("seen", true);
            } catch (Exception ignored) {
            }
            changed = true;
            prefs.edit().putBoolean("bottleUnread", true).apply();
            unlockAch("itback");
            notifyBottleBack(o.optString("name"), o.optString("text"));
        }
        if (changed) bottlePut("soloBottles", a);
    }

    void saveSoloBottle(String text, String name, int daysLater) {
        JSONArray a = bottleList("soloBottles");
        JSONObject o = new JSONObject();
        try {
            o.put("text", text);
            o.put("name", name == null ? "" : name);
            o.put("due", LocalDate.now().plusDays(daysLater).toString());
        } catch (Exception ignored) {
        }
        a.put(o);
        bottlePut("soloBottles", a);
        if (a.length() == 1) unlockAch("letter");
    }

    void buildDonate() {
        nav = 7;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(head("赞赏", "返回", this::buildSettings));

        TextView l1 = tv("赞助开发者", 13, TEXT, true);
        l1.setGravity(Gravity.CENTER);

        TextView l3 = tv("你的支持会用于继续维护这个应用", 8, MUTED, false);
        l3.setGravity(Gravity.CENTER);

        ImageView qr = new ImageView(this);
        qr.setImageResource(R.drawable.donate_qr);
        qr.setBackground(round(0xFFFFFFFF, 10));
        qr.setPadding(dp(4), dp(4), dp(4), dp(4));

        col.addView(l1, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 10));
        col.addView(qr, lp(dp(96), dp(96), 10));
        col.addView(l3, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        root.addView(col);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}


    // ---------- 反馈 ----------
    static final String FB_URL = "https://cultural-piranha-d8e05drd17fbf41.api.tcloudbasegateway.com/v1/rdb/rest/feedback";
    static final String FB_KEY = "eyJhbGciOiJSUzI1NiIsImtpZCI6IjAyZmYzZjY3LTBmMDUtNDMxMC1iZTJlLWEyNmQxOTE1YmZkYyJ9.eyJpc3MiOiJodHRwczovL2N1bHR1cmFsLXBpcmFuaGEtZDhlMDVkcmQxN2ZiZjQxLmFwLXNoYW5naGFpLnRjYi1hcGkudGVuY2VudGNsb3VkYXBpLmNvbSIsInN1YiI6ImFub24iLCJhdWQiOiJjdWx0dXJhbC1waXJhbmhhLWQ4ZTA1ZHJkMTdmYmY0MSIsImV4cCI6NDEwMDA3MDU2MiwiaWF0IjoxNzk2Mzg3MzYyLCJub25jZSI6IjdGWWV1LXdmVE5PZFhVT2JZdDZoMnciLCJhdF9oYXNoIjoiN0ZZZXUtd2ZUTk9kWFVPYll0NmgydyIsIm5hbWUiOiJBbm9ueW1vdXMiLCJzY29wZSI6ImFub255bW91cyIsInByb2plY3RfaWQiOiJjdWx0dXJhbC1waXJhbmhhLWQ4ZTA1ZHJkMTdmYmY0MSIsIm1ldGEiOnsicGxhdGZvcm0iOiJQdWJsaXNoYWJsZUtleSJ9LCJyb2xlIjoiYW5vbiIsImlzX2Fub255bW91cyI6dHJ1ZSwiYXBwX21ldGFkYXRhIjp7InByb3ZpZGVyIjoiYW5vbnltb3VzIiwicHJvdmlkZXJzIjpbImFub255bW91cyJdfSwidXNlcl9tZXRhZGF0YSI6eyJuYW1lIjoiQW5vbnltb3VzIn0sInVzZXJfdHlwZSI6IiIsImNsaWVudF90eXBlIjoiY2xpZW50X3VzZXIiLCJpc19zeXN0ZW1fYWRtaW4iOmZhbHNlfQ.F7Uasc8UxC4nbmNCW4ND-_xiGPA-CLfn63v5DWmwRyW-QBnWfd4_WyFtgm4NdDdCI8NJ3ywX0uWd9pvX2TyTuegVPEWzup2ufzfhmzAMK2UrYXZF7vjMmnfgWjlf3aJHXYcpISrM5m88-8R8RkaSAEM_rYIwFQfA_efoS4RC-RQmKjYVlZNb8r2o19qcIqGhVF84s1quzhBYy-QMd1iALMVhP5zHmP6TVB1Y16Er4lpoW_uXUnpddqC1KkJKS9XlzkoHUjqZoqqSroc3j2WpVqdNowhN3RAmNrW0xfU9P6Uh4xNOKu1j-F5l3cmnENuMw0chawp4LBnRxHpGEqUjQA";

    String userId() {
        String id = prefs.getString("userId", null);
        if (id == null) {
            id = String.valueOf(1000000 + new java.util.Random().nextInt(9000000));
            prefs.edit().putString("userId", id).apply();
        }
        return id;
    }

    String screenRes() {
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        return m.widthPixels + "x" + m.heightPixels;
    }

    String densityStr() {
        return getResources().getDisplayMetrics().densityDpi + "dpi";
    }

    void buildFeedback() {
        nav = 21;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("反馈", "返回", this::buildSettings));

        col.addView(tv("我的 ID：" + userId(), 9, pal.primary, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 10));
        col.addView(tv("遇到问题或有建议，写在这里直接发给我", 8.5f, MUTED, false),
                lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 4));

        final EditText et = new EditText(this);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f * typeScale());
        et.setTypeface(uiTypeface(false));
        et.setTextColor(TEXT);
        et.setHintTextColor(MUTED);
        et.setHint("写点什么…");
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setBackground(round(CARD, 14));
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setIncludeFontPadding(false);
        col.addView(et, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(96)));

        final TextView status = tv("", 8.5f, MUTED, false);
        status.setGravity(Gravity.CENTER);

        TextView send = tv("提交", 10.5f, ON_PRIMARY, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(round(pal.primary, 100));
        tap(send, () -> {
            String txt = et.getText().toString().trim();
            if (txt.isEmpty()) {
                Toast.makeText(this, "先写点内容", Toast.LENGTH_SHORT).show();
                return;
            }
            send.setEnabled(false);
            status.setText("正在提交…");
            status.setTextColor(MUTED);
            hideKeyboard();
            new Thread(() -> {
                String err = null;
                try {
                    JSONObject body = new JSONObject()
                            .put("user_id", userId())
                            .put("content", txt)
                            .put("version", versionName())
                            .put("model", android.os.Build.MODEL)
                            .put("manufacturer", android.os.Build.MANUFACTURER)
                            .put("os", "Android " + android.os.Build.VERSION.RELEASE)
                            .put("resolution", screenRes())
                            .put("density", densityStr())
                            .put("shape", roundScreen ? "round" : "square")
                            .put("font", "misans")
                            .put("logs", logsText());
                    HttpURLConnection c = (HttpURLConnection) new URL(FB_URL).openConnection();
                    c.setConnectTimeout(10000);
                    c.setReadTimeout(20000);
                    c.setRequestMethod("POST");
                    c.setRequestProperty("Content-Type", "application/json");
                    c.setRequestProperty("apikey", FB_KEY);
                    c.setRequestProperty("Authorization", "Bearer " + FB_KEY);
                    c.setRequestProperty("Prefer", "return=minimal");
                    c.setDoOutput(true);
                    c.getOutputStream().write(body.toString().getBytes("UTF-8"));
                    int code = c.getResponseCode();
                    if (code < 200 || code >= 300) {
                        String msg = "";
                        try {
                            InputStream eis = c.getErrorStream();
                            if (eis != null) {
                                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                                byte[] b = new byte[2048];
                                int n;
                                while ((n = eis.read(b)) > 0) bo.write(b, 0, n);
                                msg = bo.toString("UTF-8");
                            }
                        } catch (Exception ignored) {
                        }
                        err = "HTTP " + code + " " + msg;
                    }
                } catch (Exception e) {
                    err = e.getClass().getSimpleName() + ": " + e.getMessage();
                    log("feedback", "提交失败 " + err);
                }
                final String ferr = err;
                runOnUiThread(() -> {
                    send.setEnabled(true);
                    if (ferr == null) {
                        et.setText("");
                        status.setTextColor(pal.primary);
                        status.setText("已收到，谢谢");
                    } else {
                        status.setTextColor(0xFFFF8A80);
                        status.setText("提交失败：" + ferr + "（请检查手表网络）");
                    }
                });
            }).start();
        });

        col.addView(status, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        col.addView(send, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(36), 8));
        bottomSafe(col);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv);
        addIndicator(sv);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    void buildUpdate() {
        nav = 8;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("检查更新", "返回", this::buildSettings));

        TextView cur = tv("当前版本 " + versionName(), 10, MUTED, false);
        TextView status = tv("正在检查…", 11, TEXT, true);
        status.setGravity(Gravity.CENTER);
        TextView btn = tv("下载并安装", 12, ON_PRIMARY, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(round(pal.primary, 100));
        btn.setVisibility(View.GONE);
        tap(btn, () -> btn.setEnabled(true));

        final Bar prog = new Bar(pal.primary, pal.c2, dp(6), 0x22FFFFFF, 0f);
        prog.setVisibility(View.GONE);

        final TextView logTitle = tv("更新日志", 9, MUTED, false);
        final TextView logBody = tv("", 8.5f, TEXT, false);
        logBody.setLineSpacing(dp(1), 1f);
        logTitle.setVisibility(View.GONE);
        logBody.setVisibility(View.GONE);

        col.addView(cur, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 14));
        col.addView(status, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        col.addView(prog, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(6), 10));
        col.addView(btn, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(38), 12));
        col.addView(logTitle, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 14));
        col.addView(logBody, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));
        bottomSafe(col);

        // 整页一个滚动容器，避免日志区单独滚动
        ScrollView pageScroll = new ScrollView(this);
        pageScroll.setVerticalScrollBarEnabled(false);
        pageScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        pageScroll.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(pageScroll);
        addIndicator(pageScroll);

        checkUpdate(status, btn, prog, logTitle, logBody, pageScroll);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    static final String[] ACH_IDS = {"longevity", "developer", "persist", "diary", "donate", "update", "letter", "itback", "dig", "roundy", "sedulous", "birthday", "countdown", "egg"};
    static final String[] ACH_NAMES = {"寿比南山", "试图打开开发者", "坚持不懈", "今天结束了", "富二代", "发现新功能", "第一封信", "它回来了", "考古", "圆圆的", "Sedulous", "生日快乐", "可计日而待矣", "彩蛋"};
    static final String[] ACH_DESC = {"人生超过 30000 天时解锁", "连续点击关于页图标 5 次", "连续点击关于页图标 10 下", "写下第一篇今日小日记", "点开赞赏页时解锁", "第一次更新应用后解锁", "第一次封好漂流瓶时解锁", "漂流瓶漂回来的时候解锁", "第一次打开历史上的今天", "在圆形的表盘上打开应用", "第一次开始番茄钟计时", "生日当天打开应用时解锁", "第一次设置倒数日时解锁", "在关于页连点图标 20 次"};
    static final boolean[] ACH_HIDDEN = {false, false, false, false, false, false, false, false, false, false, false, false, false, true};
    int iconTaps = 0;
    long iconTapAt = 0;

    boolean hasAch(String id) {
        return prefs.getBoolean("ach_" + id, false);
    }

    class AchToast extends View {
        final String label, title;
        final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint bp = new Paint();
        final Typeface face;

        AchToast(String label, String title) {
            super(MainActivity.this);
            this.label = label;
            this.title = title;
            Typeface f = null;
            try {
                f = getResources().getFont(R.font.pixel);
            } catch (Throwable ignored) {
            }
            face = f != null ? f : uiTypeface(true);
            tp.setTypeface(face);
            tp.setAntiAlias(false);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float b = dp(2);
            // body
            bp.setColor(0xFF3C3C3C);
            c.drawRect(0, 0, w, h, bp);
            // bevel: top/left light, bottom/right dark
            bp.setColor(0xFFA8A8A8);
            c.drawRect(0, 0, w, b, bp);
            c.drawRect(0, 0, b, h, bp);
            bp.setColor(0xFF1E1E1E);
            c.drawRect(0, h - b, w, h, bp);
            c.drawRect(w - b, 0, w, h, bp);

            // pixel icon (8x8 star)
            float is = dp(16);
            float ix = dp(7), iy = (h - is) / 2f;
            int[][] star = {
                    {0,0,0,1,1,0,0,0},
                    {0,0,0,1,1,0,0,0},
                    {0,1,1,1,1,1,1,0},
                    {1,1,1,1,1,1,1,1},
                    {0,1,1,1,1,1,1,0},
                    {0,0,1,1,1,1,0,0},
                    {0,1,0,0,0,0,1,0},
                    {1,0,0,0,0,0,0,1},
            };
            float px = is / 8f;
            for (int r = 0; r < 8; r++) {
                for (int q = 0; q < 8; q++) {
                    if (star[r][q] == 0) continue;
                    bp.setColor(0xFFFFE24A);
                    c.drawRect(ix + q * px, iy + r * px, ix + (q + 1) * px, iy + (r + 1) * px, bp);
                }
            }

            float tx = ix + is + dp(6);
            tp.setColor(0xFFFFFFFF);
            tp.setTextSize(dp(7));
            c.drawText(label, tx, dp(12), tp);
            tp.setColor(0xFFFFE24A);
            tp.setTextSize(dp(9));
            c.drawText(title, tx, dp(24), tp);
        }
    }

    void showAchievement(String name) {
        final FrameLayout host = (FrameLayout) getWindow().getDecorView();
        final AchToast toast = new AchToast("成就达成！", name);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(150), dp(30));
        lp.gravity = Gravity.TOP | Gravity.RIGHT;
        lp.topMargin = dp(8);
        lp.rightMargin = dp(8);
        host.addView(toast, lp);
        toast.post(() -> {
            final float out = toast.getWidth() + dp(20);
            toast.setTranslationX(out);
            toast.setAlpha(1f);
            toast.animate().translationX(0f).setDuration(260).start();
            toast.postDelayed(() -> toast.animate().translationX(out).setDuration(220)
                    .withEndAction(() -> host.removeView(toast)).start(), 2900);
        });
    }

    void unlockAch(String id) {
        if (hasAch(id)) return;
        prefs.edit().putBoolean("ach_" + id, true)
                .putLong("ach_" + id + "_at", System.currentTimeMillis()).apply();
        showAchievement(ACH_NAMES[java.util.Arrays.asList(ACH_IDS).indexOf(id)]);
        if (nav == 15) buildAchievements();
        if (nav == 16) buildAbout();
        if (nav == 17) buildMain();
        if (nav == 19) buildPomodoro();
        if (nav == 20) buildPomodoroSettings();
        if (nav == 21) buildFeedback();
        if (nav == 22) buildPrivacy();
        if (nav == 23) buildFontPicker();
        if (nav == 24) buildSchedule();
        if (nav == 25) buildScheduleAdd();
    }

    String diaryKey(LocalDate d) {
        return "diary_" + d.toString();
    }

    String diaryOf(LocalDate d) {
        return prefs.getString(diaryKey(d), "");
    }

    java.util.Set<Integer> diaryDays(int year, int month) {
        java.util.Set<Integer> set = new java.util.HashSet<>();
        String prefix = String.format("diary_%04d-%02d-", year, month);
        for (String k : prefs.getAll().keySet()) {
            if (!k.startsWith(prefix)) continue;
            try {
                set.add(Integer.parseInt(k.substring(prefix.length())));
            } catch (Exception ignored) {
            }
        }
        return set;
    }

    JSONArray countdowns() {
        try {
            return new JSONArray(prefs.getString("countdowns", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    void saveCountdowns(JSONArray a) {
        prefs.edit().putString("countdowns", a.toString()).apply();
    }

    int cmpVersion(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? parseIntSafe(x[i]) : 0;
            int q = i < y.length ? parseIntSafe(y[i]) : 0;
            if (p != q) return p - q;
        }
        return 0;
    }

    int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    static final String[][] CHANGELOG = {
            {"2.1", "· 新增日程：可选未来日期，今天的安排按时排序\n"
                    + "· 倒数日改用日历选择日期\n"
                    + "· 新增启动动画：图标与「3万天」淡入居中后放大进入\n"
                    + "· 漂流瓶到期发系统通知，主界面卡片显示红点\n"
                    + "· 圆屏下所有页面统一使用弧形滑动指示器，贴合表盘弧度\n"
                    + "· 番茄钟运行时在系统通知中显示剩余时间\n"
                    + "· 图标换为高分辨率版本，边缘更清晰"},
            {"2.0", "· 新增番茄钟：学习 / 短休息 / 长休息、轮次统计、到点震动提醒\n"
                    + "· 番茄钟方屏沿圆角描边，圆屏满屏圆环，左右滑动切换计时与设置\n"
                    + "· 新增漂流瓶：写给未来的自己，可给瓶子命名，到期后才会显示内容\n"
                    + "· 新增反馈功能：显示 7 位用户 ID，自动附带机型、系统、分辨率、屏幕形状与运行日志\n"
                    + "· 新增隐私政策页面\n"
                    + "· 检查更新支持展示更新日志\n"
                    + "· 新增 6 个成就：第一封信、它回来了、考古、圆圆的、Sedulous、坚持不懈（共 12 个）\n"
                    + "· 新增像素字体开关与多套主题色\n"
                    + "· 圆屏下卡片随滚动缩放，贴合表盘"},
            {"1.3.6", "· 新增日历与今日小日记\n· 人生格子与阶段进度\n· 支持倒计时"},
    };

    String localChangelog(String ver) {
        for (String[] row : CHANGELOG) {
            if (row[0].equals(ver)) return row[1];
        }
        return "";
    }

    void checkUpdate(final TextView status, final TextView btn, final Bar prog,
                     final TextView logTitle, final TextView logBody, final View logScroll) {
        new Thread(() -> {
            String tag = null, url = null, err = null, notes = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(
                        "https://api.github.com/repos/chen1ncx/ThirtyThousandDays/releases/latest").openConnection();
                c.setRequestProperty("User-Agent", "3wantian");
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                int code = c.getResponseCode();
                if (code == 404) {
                    tag = "";
                } else if (code != 200) {
                    throw new Exception("HTTP " + code);
                } else {
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    try (InputStream in = c.getInputStream()) {
                        byte[] buf = new byte[4096];
                        int n;
                        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                    }
                    JSONObject o = new JSONObject(bo.toString("UTF-8"));
                    tag = o.optString("tag_name", "");
                    notes = o.optString("body", "");
                    JSONArray assets = o.optJSONArray("assets");
                    if (assets != null && assets.length() > 0) {
                        url = assets.getJSONObject(0).optString("browser_download_url", null);
                    }
                }
            } catch (Exception e) {
                err = e.getClass().getSimpleName();
            }
            Log.d("3WU", "tag=" + tag + " url=" + url + " err=" + err);
            final String ftag = tag, furl = url, ferr = err, fnotes = notes;
            runOnUiThread(() -> {
                if (ferr != null) {
                    status.setText("检查失败：" + ferr + "\n请确认手表网络");
                    return;
                }
                String latest = ftag.startsWith("v") ? ftag.substring(1) : ftag;
                if (latest.isEmpty()) {
                    status.setText("还没有发布版本");
                    return;
                }
                String shownNotes = (fnotes != null && !fnotes.trim().isEmpty())
                        ? fnotes.trim() : localChangelog(versionName());
                if (!shownNotes.isEmpty()) {
                    logBody.setVisibility(View.VISIBLE);
                    String head = (latest != null && !latest.isEmpty()
                            ? "v" + latest + "\n\n" : "本版更新\n\n") + shownNotes;
                    logBody.setText(head);
                    logTitle.setVisibility(View.VISIBLE);
                    logScroll.setVisibility(View.VISIBLE);
                    logScroll.post(() -> logScroll.scrollTo(0, 0));
                }
                if (cmpVersion(latest, versionName()) > 0 && furl != null) {
                    status.setText("发现新版本 " + latest);
                    btn.setVisibility(View.VISIBLE);
                    final String u = furl;
                    btn.setOnClickListener(v -> downloadAndInstall(u, status, btn, prog));
                } else {
                    status.setText("已是最新版本 " + versionName());
                }
            });
        }).start();
    }

    void downloadAndInstall(final String url, final TextView status, final TextView btn, final Bar prog) {
        runOnUiThread(() -> {
            status.setText("正在下载…");
            btn.setEnabled(false);
            btn.setText("下载中");
            prog.setVisibility(View.VISIBLE);
            prog.pct = 0f;
            prog.invalidate();
        });
        new Thread(() -> {
            try {
                PackageInstaller pi = getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams p =
                        new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setRequestProperty("User-Agent", "3wantian");
                c.setConnectTimeout(10000);
                c.setReadTimeout(15000);
                long total = c.getContentLength();
                int id = pi.createSession(p);
                PackageInstaller.Session session = pi.openSession(id);
                long done = 0;
                int lastPct = -1;
                try (InputStream in = c.getInputStream();
                     OutputStream out = session.openWrite("base.apk", 0, total > 0 ? total : -1)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        if (total > 0) {
                            int pct = (int) (done * 100 / total);
                            if (pct != lastPct) {
                                lastPct = pct;
                                final float f = Math.min(1f, done / (float) total);
                                final int pp = pct;
                                runOnUiThread(() -> {
                                    prog.pct = f;
                                    prog.invalidate();
                                    status.setText("正在下载 " + pp + "%");
                                });
                            }
                        }
                    }
                    session.fsync(out);
                }
                runOnUiThread(() -> {
                    status.setText("下载完成，正在安装…");
                    prog.setVisibility(View.GONE);
                    btn.setText("安装中");
                });
                Intent i = new Intent(this, InstallReceiver.class);
                PendingIntent pend = PendingIntent.getBroadcast(this, id, i, PendingIntent.FLAG_UPDATE_CURRENT);
                session.commit(pend.getIntentSender());
            } catch (Exception e) {
                runOnUiThread(() -> {
                    status.setText("下载失败：" + e.getClass().getSimpleName());
                    prog.setVisibility(View.GONE);
                    btn.setEnabled(true);
                    btn.setText("重试");
                });
            }
        }).start();
    }

    int versionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }


    // ---------- 隐私政策 ----------
    static final String PRIVACY_TEXT =
            "3万天 隐私政策\n" +
            "更新日期：2026 年 12 月\n\n" +
            "一、我们收集什么\n" +
            "1. 生日日期\n" +
            "用于计算你已经活了多少天。只保存在你的手表本地，不会上传。\n\n" +
            "2. 日记内容\n" +
            "你写下的小日记。只保存在手表本地，不会上传。\n\n" +
            "3. 漂流瓶\n" +
            "写给未来的自己的文字与瓶子名称。只保存在手表本地，不会上传。\n\n" +
            "4. 成就与设置\n" +
            "已解锁的成就、主题色、字体、屏幕形状等偏好。只保存在本地。\n\n" +
            "5. 字体\n" +
            "应用内置 MiSans 字体。你也可以在应用内添加自己的 .ttf / .otf 字体，\n" +
            "该字体文件会被复制到应用私有目录，不会上传到任何服务器。\n\n" +
            "6. 反馈内容（仅当你主动提交）\n" +
            "你填写的反馈文字，以及为了定位问题而附带的信息：\n" +
            "· 7 位随机用户 ID（不含任何身份信息）\n" +
            "· 应用版本号\n" +
            "· 设备型号与厂商\n" +
            "· 系统版本\n" +
            "· 屏幕分辨率与像素密度\n" +
            "· 屏幕形状（圆屏/方屏）\n" +
            "· 界面字体设置\n" +
            "反馈通过腾讯云开发 CloudBase（中国上海节点）存储，仅开发者本人可查看。\n\n" +
            "二、我们不收集什么\n" +
            "· 不收集你的姓名、手机号、邮箱、位置、通讯录\n" +
            "· 不读取相册、麦克风、摄像头\n" +
            "· 仅在选择自定义字体时读取字体文件（.ttf/.otf），不读取其他文件\n" +
            "· 不含任何广告 SDK、统计 SDK\n" +
            "· 不做用户画像，不向任何第三方出售或共享数据\n\n" +
            "三、网络请求\n" +
            "应用只在两种情况下联网：\n" +
            "1. 检查更新：向 GitHub 查询最新版本号\n" +
            "2. 提交反馈：向腾讯云开发 CloudBase（中国上海）写入你填写的反馈\n" +
            "除此之外，应用完全离线运行。\n\n" +
            "四、数据保存多久\n" +
            "· 本地数据：直到你卸载应用或在应用内清除\n" +
            "· 反馈数据：开发者查看并处理问题后保留，可随时申请删除\n\n" +
            "五、你的权利\n" +
            "· 你可以随时在应用内删除日记、漂流瓶等内容\n" +
            "· 卸载应用会清除全部本地数据\n" +
            "· 如需删除已提交的反馈，可通过下方方式联系开发者\n\n" +
            "六、个人信息\n" +
            "· 应用不收集姓名、手机号、邮箱等可识别身份的信息\n" +
            "· 反馈中的 7 位用户 ID 由本地随机生成，无法反查到具体个人\n" +
            "· 你可以选择不提交反馈，这不影响应用的任何功能\n" +
            "· 设备信息仅在提交反馈时附带，用于定位显示与兼容性问题\n\n" +
            "七、联系方式\n" +
            "QQ 群：1137972624\n" +
            "反馈入口：设置 → 反馈\n\n" +
            "八、政策变更\n" +
            "如果本政策发生变更，会在应用内更新并注明更新日期。\n";

    void buildPrivacy() {
        nav = 22;
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("隐私政策", "返回", this::buildAbout));

        TextView body = tv(PRIVACY_TEXT, 8.5f, 0xFFBFC5D2, false);
        body.setLineSpacing(dp(2), 1f);
        col.addView(body, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));
        bottomSafe(col);

        sv.addView(col);
        root.addView(sv);
        addIndicator(sv);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    void buildAbout() {
        nav = 3;
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(head("关于", "返回", this::buildSettings));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher);
        tap(icon, () -> {
            long now = System.currentTimeMillis();
            if (now - iconTapAt > 2000) iconTaps = 0;
            iconTapAt = now;
            int n = ++iconTaps;
            if (n == 5) unlockAch("developer");
            if (n == 10) unlockAch("persist");
            if (n >= 20) {
                iconTaps = 0;
                unlockAch("egg");
                buildDeviceInfo();
            }
        });
        col.addView(icon, lp(dp(48), dp(48), 4));

        TextView name = tv("3万天", 15, TEXT, true);
        name.setGravity(Gravity.CENTER);
        TextView ver = tv(versionName(), 9, MUTED, false);
        ver.setGravity(Gravity.CENTER);
        TextView desc = tv("灵感来源于一句话：人生不过 3 万天\n我们让你的每一天，都变得有意义", 8.5f, 0xFFBFC5D2, false);
        desc.setGravity(Gravity.CENTER);
        desc.setLineSpacing(dp(3), 1f);
        TextView author = tv("作者：YukioZola@0o0社区·0o0.site", 8.5f, MUTED, false);
        author.setGravity(Gravity.CENTER);
        TextView credit = tv("@DeepSeek Harness", 8, pal.primary, true);
        credit.setGravity(Gravity.CENTER);

        col.addView(name, lp(ViewGroup.LayoutParams.WRAP_CONTENT, -1, 7));
        col.addView(ver, lp(ViewGroup.LayoutParams.WRAP_CONTENT, -1, 2));
        col.addView(desc, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        col.addView(author, lp(ViewGroup.LayoutParams.WRAP_CONTENT, -1, 10));
        col.addView(credit, lp(ViewGroup.LayoutParams.WRAP_CONTENT, -1, 4));
        TextView fb = tv("反馈：QQ群 1137972624", 9, MUTED, false);
        fb.setGravity(Gravity.CENTER);
        col.addView(fb, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));

        col.addView(rowItem("隐私政策", this::buildPrivacy), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(44), 8));
        col.addView(rowItem("开放源代码许可", this::buildLicenses), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(44), 8));

        sv.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv);
        addIndicator(sv);
            if (nav != 0 && nav != 1) glassifyIfDeepPage();
}

    @Override
    public void onBackPressed() {
        if (nav == 1) buildMain();
        else if (nav == 2 || nav == 3) buildSettings();
        else if (nav == 4 && birth != null) buildSettings();
        else if (nav == 5) buildSettings();
        else if (nav == 7 || nav == 8) buildSettings();
        else super.onBackPressed();
    }

    class BounceScrollView extends ScrollView {
        float lastEventY, excess;
        ValueAnimator spring;

        BounceScrollView() {
            super(MainActivity.this);
            setOverScrollMode(View.OVER_SCROLL_NEVER);
        }

        boolean atTop() {
            return getScrollY() <= 0;
        }

        boolean atBottom() {
            View c = getChildAt(0);
            if (c == null) return false;
            return getScrollY() >= Math.max(0, c.getHeight() - getHeight());
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            View c = getChildAt(0);
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastEventY = ev.getY();
                    excess = 0;
                    if (spring != null) spring.cancel();
                    if (c != null) c.setTranslationY(0);
                    break;
                case MotionEvent.ACTION_MOVE: {
                    float dy = ev.getY() - lastEventY;
                    lastEventY = ev.getY();
                    if (c != null) {
                        int range = Math.max(0, c.getHeight() - getHeight());
                        boolean outward = (getScrollY() <= 0 && dy > 0)
                                || (range > 0 && getScrollY() >= range && dy < 0);
                        if (outward) {
                            float max = dp(60);
                            excess += dy * 0.5f;
                            if (excess > max) excess = max + (excess - max) * 0.25f;
                            if (excess < -max) excess = -max + (excess + max) * 0.25f;
                            c.setTranslationY(excess);
                        } else if (excess != 0) {
                            excess = 0;
                            c.setTranslationY(0);
                        }
                    }
                    break;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    springBack();
                    break;
            }
            return super.onTouchEvent(ev);
        }

        void springBack() {
            View c = getChildAt(0);
            if (c == null) return;
            if (Math.abs(excess) < 0.5f) {
                excess = 0;
                c.setTranslationY(0);
                return;
            }
            if (spring != null) spring.cancel();
            spring = ValueAnimator.ofFloat(excess, 0f);
            spring.setDuration(560);
            spring.setInterpolator(new OvershootInterpolator(3.2f));
            spring.addUpdateListener(a -> {
                excess = (float) a.getAnimatedValue();
                c.setTranslationY(excess);
            });
            spring.start();
        }
    }

    class SmoothScrollView extends ScrollView {
        float lastY;
        boolean dragging;
        VelocityTracker vt;

        SmoothScrollView() {
            super(MainActivity.this);
            setOverScrollMode(View.OVER_SCROLL_NEVER);
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastY = ev.getY();
                    dragging = false;
                    if (vt != null) vt.recycle();
                    vt = VelocityTracker.obtain();
                    vt.addMovement(ev);
                    return false;
                case MotionEvent.ACTION_MOVE:
                    if (vt != null) vt.addMovement(ev);
                    if (!dragging && Math.abs(ev.getY() - lastY) > dp(4)) dragging = true;
                    return dragging;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (vt != null) {
                        vt.recycle();
                        vt = null;
                    }
                    return dragging;
            }
            return super.onInterceptTouchEvent(ev);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (!dragging) return super.onTouchEvent(ev);
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_MOVE: {
                    if (vt != null) vt.addMovement(ev);
                    float y = ev.getY();
                    scrollBy(0, (int) (lastY - y));
                    lastY = y;
                    return true;
                }
                case MotionEvent.ACTION_UP: {
                    if (vt != null) {
                        vt.computeCurrentVelocity(1000);
                        fling((int) -vt.getYVelocity());
                        vt.recycle();
                        vt = null;
                    }
                    dragging = false;
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    if (vt != null) {
                        vt.recycle();
                        vt = null;
                    }
                    return true;
            }
            return true;
        }
    }

    class ScalingList extends ViewGroup {
        final int gap;
        View indicator;
        float offset = 0f, lastY, downY;
        boolean dragging;
        ValueAnimator anim;
        VelocityTracker vt;
        int contentH = 0;

        ScalingList() {
            this(dp(6));
        }

        ScalingList(int gapPx) {
            super(MainActivity.this);
            this.gap = gapPx;
            setClipChildren(false);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int w = MeasureSpec.getSize(widthSpec);
            int wm = MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY);
            int total = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                ViewGroup.LayoutParams lp = c.getLayoutParams();
                int hm = lp != null && lp.height > 0
                        ? MeasureSpec.makeMeasureSpec(lp.height, MeasureSpec.EXACTLY)
                        : MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
                c.measure(wm, hm);
                total += c.getMeasuredHeight() + gap;
            }
            contentH = total;
            setMeasuredDimension(w, MeasureSpec.getSize(heightSpec));
        }

        int contentHeight() {
            return contentH;
        }

        int maxOffset() {
            return Math.max(0, contentHeight() - getHeight());
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int w = r - l;
            int y = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                int h = c.getMeasuredHeight();
                c.layout(0, y, w, y + h);
                y += h + gap;
            }
            applyTransform();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            for (int i = 0; i < getChildCount(); i++) {
                getChildAt(i).setLayerType(LAYER_TYPE_HARDWARE, null);
            }
        }

        void applyTransform() {
            int h = getHeight();
            if (h <= 0) return;
            float half = h / 2f;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                c.setTranslationY(-offset);
                float cy = c.getTop() + c.getHeight() / 2f - offset;
                float d = Math.min(1f, Math.abs(cy - half) / half);
                float scale = 1f - 0.16f * d;
                c.setScaleX(scale);
                c.setScaleY(scale);
                c.setAlpha(1f - 0.55f * d);
            }
            if (indicator instanceof ScrollBar) ((ScrollBar) indicator).bump();
            else if (indicator != null) indicator.postInvalidateOnAnimation();
        }

        float stopFor(int index) {
            View c = getChildAt(index);
            if (c == null) return offset;
            return c.getTop() + c.getHeight() / 2f - getHeight() / 2f;
        }

        void snap(float velocityPxPerSec) {
            // fling: project where inertia would carry us, snap to nearest item there
            float projected = offset - velocityPxPerSec * 0.18f;
            projected = Math.max(0, Math.min(maxOffset(), projected));
            int n = getChildCount();
            int best = 0;
            float bestD = Float.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                float st = Math.max(0, Math.min(maxOffset(), stopFor(i)));
                float d = Math.abs(st - projected);
                if (d < bestD) {
                    bestD = d;
                    best = i;
                }
            }
            float target = Math.max(0, Math.min(maxOffset(), stopFor(best)));
            float dist = Math.abs(target - offset);
            long dur = Math.max(220, Math.min(520, (long) (180 + dist * 0.9f)));
            if (anim != null) anim.cancel();
            anim = ValueAnimator.ofFloat(offset, target);
            anim.setDuration(dur);
            anim.setInterpolator(new DecelerateInterpolator(2.2f));
            anim.addUpdateListener(a -> {
                offset = (float) a.getAnimatedValue();
                applyTransform();
            });
            anim.start();
        }

        @Override
        public boolean onGenericMotionEvent(MotionEvent ev) {
            if (ev.getActionMasked() == MotionEvent.ACTION_SCROLL) {
                float v = ev.getAxisValue(MotionEvent.AXIS_SCROLL);
                if (v == 0f) v = ev.getAxisValue(MotionEvent.AXIS_VSCROLL);
                if (v != 0f) {
                    offset = Math.max(0f, Math.min(maxOffset(), offset - v * dp(56)));
                    applyTransform();
                    return true;
                }
            }
            return super.onGenericMotionEvent(ev);
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent ev) {
            if (vt != null) vt.addMovement(ev);
            if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
                downY = ev.getY();
                lastY = ev.getY();
                dragging = false;
                if (anim != null) anim.cancel();
                if (vt != null) vt.recycle();
                vt = VelocityTracker.obtain();
                vt.addMovement(ev);
            } else if (ev.getActionMasked() == MotionEvent.ACTION_MOVE) {
                if (!dragging && Math.abs(ev.getY() - downY) > dp(3)) {
                    dragging = true;
                    lastY = ev.getY();
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (vt != null) vt.addMovement(ev);
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_MOVE: {
                    float dy = ev.getY() - lastY;
                    lastY = ev.getY();
                    float max = maxOffset();
                    offset -= dy;
                    if (offset < 0) offset = offset * 0.35f;
                    if (offset > max) offset = max + (offset - max) * 0.35f;
                    offset = Math.max(-dp(24), Math.min(max + dp(24), offset));
                    applyTransform();
                    return true;
                }
                case MotionEvent.ACTION_UP: {
                    float v = 0f;
                    if (vt != null) {
                        vt.computeCurrentVelocity(1000);
                        v = vt.getYVelocity();
                        vt.recycle();
                        vt = null;
                    }
                    snap(v);
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    if (vt != null) {
                        vt.recycle();
                        vt = null;
                    }
                    snap(0f);
                    return true;
            }
            return true;
        }
    }

    class Switch extends View {
        boolean on;
        float prog;
        final Paint sp2 = new Paint(Paint.ANTI_ALIAS_FLAG);

        Switch(boolean start) {
            super(MainActivity.this);
            on = start;
            prog = start ? 1f : 0f;
            setClickable(true);
        }

        void toggle() {
            on = !on;
            ValueAnimator a = ValueAnimator.ofFloat(prog, on ? 1f : 0f);
            a.setDuration(180);
            a.addUpdateListener(x -> {
                prog = (float) x.getAnimatedValue();
                invalidate();
            });
            a.start();
        }

        @Override
        protected void onDraw(Canvas c) {
            float h = getHeight(), w = getWidth();
            float th = Math.min(h, dp(26)), ty = (h - th) / 2f;
            float r = th / 2f;
            sp2.setColor(0xFF3A4152);
            c.drawRoundRect(new RectF(0, ty, w, ty + th), r, r, sp2);
            sp2.setColor(pal.primary);
            sp2.setAlpha((int) (255 * prog));
            c.drawRoundRect(new RectF(0, ty, w, ty + th), r, r, sp2);
            sp2.setAlpha(255);
            float kr = r - dp(3);
            float kx = dp(3) + kr + (w - 2 * dp(3) - 2 * kr) * prog;
            sp2.setColor(0xFFFFFFFF);
            c.drawCircle(kx, ty + r, kr, sp2);
        }
    }

    class ScrollBar extends View {
        final ScrollView sv;
        final ScalingList sl;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float shownPos = -1f, velocity = 0f;
        float shownSize = -1f;
        float alpha = 0f;
        long lastBump = 0;

        ScrollBar(ScrollView sv) {
            super(MainActivity.this);
            this.sv = sv;
            this.sl = null;
        }

        ScrollBar(ScalingList sl) {
            super(MainActivity.this);
            this.sl = sl;
            this.sv = null;
        }

        void bump() {
            lastBump = System.currentTimeMillis();
            postInvalidateOnAnimation();
        }

        void springTo(float target) {
            if (shownPos < 0) shownPos = target;
            velocity += (target - shownPos) * 0.32f;
            velocity *= 0.55f;
            shownPos += velocity;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int content, viewport;
            float target;
            if (sl != null) {
                content = sl.contentHeight();
                viewport = sl.getHeight();
                if (viewport <= 0 || content <= viewport) return;
                float maxOff = sl.maxOffset();
                target = maxOff <= 0 ? 0 : Math.min(1f, Math.max(0f, sl.offset / maxOff));
            } else {
                View child = sv.getChildAt(0);
                if (child == null) return;
                content = child.getHeight();
                viewport = sv.getHeight();
                if (viewport <= 0 || content <= viewport) return;
                float maxScroll = content - viewport;
                target = maxScroll <= 0 ? 0 : Math.min(1f, Math.max(0f, sv.getScrollY() / maxScroll));
            }

            float sizeFrac = Math.min(1f, viewport / (float) content);
            springTo(target);
            if (shownSize < 0) shownSize = sizeFrac;
            shownSize += (sizeFrac - shownSize) * 0.25f;

            boolean show = System.currentTimeMillis() - lastBump < 2000;
            float alphaTarget = show ? 1f : 0f;
            alpha += (alphaTarget - alpha) * (show ? 0.35f : 0.10f);

            boolean moving = Math.abs(target - shownPos) > 0.0004f
                    || Math.abs(velocity) > 0.0004f
                    || Math.abs(sizeFrac - shownSize) > 0.002f
                    || Math.abs(alphaTarget - alpha) > 0.01f;
            if (moving) {
                postInvalidateOnAnimation();
            } else if (show) {
                long untilFade = 2000 - (System.currentTimeMillis() - lastBump) + 40;
                postInvalidateDelayed(Math.max(60, untilFade));
            }

            if (alpha < 0.02f) return;

            float pos = Math.min(1f, Math.max(0f, shownPos));
            float start = pos * (1f - shownSize);

            if (roundScreen) {
                drawCurved(canvas, getWidth(), getHeight(), start, shownSize);
            } else {
                drawStraight(canvas, getWidth(), getHeight(), start, shownSize);
            }
        }

        int trackColor() {
            int a = (int) (0x4D * alpha);
            return (a << 24) | 0xFFFFFF;
        }

        int thumbColor() {
            int a = (int) (0xC6 * alpha);
            return (a << 24) | 0xC6C6C7;
        }

        // androidx.wear.compose.material drawStraightIndicator, verbatim geometry
        void drawStraight(Canvas canvas, float w, float h, float start, float size) {
            float padPx = dp(2), widthPx = dp(4), heightPx = dp(50);
            float x = w - padPx - widthPx / 2f;
            float top = (h - heightPx) / 2f;
            float bottom = top + heightPx;

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(widthPx);

            p.setColor(trackColor());
            canvas.drawLine(x, top, x, bottom, p);

            p.setColor(thumbColor());
            canvas.drawLine(x, top + (bottom - top) * start,
                    x, top + (bottom - top) * (start + size), p);
            p.setStyle(Paint.Style.FILL);
        }

        // androidx.wear.compose.material drawCurvedIndicator, verbatim geometry
        void drawCurved(Canvas canvas, float w, float h, float start, float size) {
            float padPx = dp(2), widthPx = dp(4), heightPx = dp(50);
            // 以整块屏幕的圆为准，保证弧线贴合表盘弧度
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            float sw = dm.widthPixels, sh = dm.heightPixels;
            float diameter = Math.min(sw, sh);
            float usableHalf = diameter / 2f - padPx;
            float sweep = (float) Math.toDegrees(2 * Math.asin(Math.min(1, (heightPx / 2f) / usableHalf)));

            int[] loc = new int[2];
            getLocationInWindow(loc);
            float arcW = diameter - 2 * padPx - widthPx;
            // 圆心在屏幕中心，换算到本视图坐标系
            float cx = sw / 2f - loc[0];
            float cy = sh / 2f - loc[1];
            float left = cx - arcW / 2f;
            float top = cy - arcW / 2f;
            RectF arc = new RectF(left, top, left + arcW, top + arcW);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(widthPx);

            p.setColor(trackColor());
            canvas.drawArc(arc, -sweep / 2f, sweep, false, p);

            p.setColor(thumbColor());
            canvas.drawArc(arc, sweep * (-0.5f + start), sweep * size, false, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    class PaletteView extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);

        PaletteView() {
            super(MainActivity.this);
            t.setTextAlign(Paint.Align.CENTER);
            t.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cw = getWidth() / 3f, ch = getHeight() / 2f;
            float r = Math.min(cw * 0.32f, ch * 0.27f);
            t.setTextSize(sp(10));
            for (int i = 0; i < PALETTES.length; i++) {
                float cx = (i % 3 + 0.5f) * cw;
                float cy = (i / 3) * ch + ch * 0.36f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(PALETTES[i].primary);
                canvas.drawCircle(cx, cy, r, p);
                if (i == palIdx) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(2));
                    p.setColor(0xFFFFFFFF);
                    canvas.drawCircle(cx, cy, r + dp(3), p);
                    p.setStyle(Paint.Style.FILL);
                }
                t.setColor(i == palIdx ? TEXT : MUTED);
                canvas.drawText(PALETTES[i].name, cx, cy + r + sp(13), t);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_UP) {
                int c = (int) (e.getX() / (getWidth() / 3f));
                int rw = (int) (e.getY() / (getHeight() / 2f));
                if (c >= 0 && c < 3 && rw >= 0 && rw < 2) {
                    int i = rw * 3 + c;
                    palIdx = i;
                    pal = PALETTES[i];
                    prefs.edit().putInt("theme", i).apply();
                    invalidate();
                    postDelayed(MainActivity.this::buildThemes, 140);
                }
            }
            return true;
        }
    }

    class Chevron extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Chevron() {
            super(MainActivity.this);
            setBackground(pill(0x1FFFFFFF));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1.4f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(0xE6FFFFFF);
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float s = getHeight() * 0.13f;
            float ox = s * 0.8f;
            c.drawLine(cx - ox, cy - s, cx + ox, cy, p);
            c.drawLine(cx + ox, cy, cx - ox, cy + s, p);
        }
    }

    class Bar extends View {
        final int c1, c2, track;
        float pct;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Bar(int c1, int c2, int height, int track, float pct) {
            super(MainActivity.this);
            this.c1 = c1;
            this.c2 = c2;
            this.track = track;
            this.pct = pct;
        }

        void animateTo(float target, int ms) {
            ValueAnimator a = ValueAnimator.ofFloat(pct, target);
            a.setDuration(ms);
            a.setInterpolator(new OvershootInterpolator(2.2f));
            a.addUpdateListener(an -> {
                pct = (float) an.getAnimatedValue();
                invalidate();
            });
            a.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight(), r = h / 2f;
            paint.setShader(null);
            paint.setColor(track);
            canvas.drawRoundRect(new RectF(0, 0, w, h), r, r, paint);
            float fw = Math.max(h, w * pct);
            paint.setShader(new LinearGradient(0, 0, Math.max(w, 1), 0, c1, c2, Shader.TileMode.CLAMP));
            canvas.save();
            canvas.clipRect(new RectF(0, 0, fw, h));
            canvas.drawRoundRect(new RectF(0, 0, w, h), r, r, paint);
            canvas.restore();
            paint.setShader(null);
        }
    }

    class Dots extends View {
        final Palette pal;
        final long days;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);

        Dots(Palette pal, long days) {
            super(MainActivity.this);
            this.pal = pal;
            this.days = days;
            ring.setStyle(Paint.Style.STROKE);
        }

        Bitmap cache;
        float pulse = 0f;
        ValueAnimator pulseAnim;

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            pulseAnim = ValueAnimator.ofFloat(0f, 1f);
            pulseAnim.setDuration(1150);
            pulseAnim.setRepeatCount(ValueAnimator.INFINITE);
            pulseAnim.setRepeatMode(ValueAnimator.REVERSE);
            pulseAnim.setInterpolator(new AccelerateDecelerateInterpolator());
            pulseAnim.addUpdateListener(a -> {
                pulse = (float) a.getAnimatedValue();
                invalidate();
            });
            pulseAnim.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (pulseAnim != null) pulseAnim.cancel();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            cache = null;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int cols = 25, rows = 12, total = cols * rows;
            if (cache == null && getWidth() > 0 && getHeight() > 0) {
                cache = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
                drawDots(new Canvas(cache), cols, rows, total);
            }
            if (cache != null) canvas.drawBitmap(cache, 0, 0, null);
            int now = (int) Math.min(total - 1L, Math.max(0L, days / 100));
            float cell = Math.min(getWidth() / (float) cols, getHeight() / (float) rows);
            float r = cell * 0.30f;
            float ox = (getWidth() - cell * cols) / 2f;
            float oy = (getHeight() - cell * rows) / 2f;
            float cx = ox + (now % cols + 0.5f) * cell;
            float cy = oy + (now / cols + 0.5f) * cell;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(pal.accent);
            paint.setAlpha((int) (255 * (0.30f + 0.70f * pulse)));
            canvas.drawCircle(cx, cy, r * (1.20f + 0.80f * pulse), paint);
            paint.setAlpha(255);
        }

        void drawDots(Canvas canvas, int cols, int rows, int total) {
            float cell = Math.min(getWidth() / (float) cols, getHeight() / (float) rows);
            float r = cell * 0.30f;
            float ox = (getWidth() - cell * cols) / 2f;
            float oy = (getHeight() - cell * rows) / 2f;
            int now = (int) Math.min(total - 1, Math.max(0, days / 100));
            for (int i = 0; i < total; i++) {
                float cx = ox + (i % cols + 0.5f) * cell;
                float cy = oy + (i / cols + 0.5f) * cell;
                if (i == now) {
                    continue;
                } else if (i < now) {
                    paint.setColor(pal.primary);
                    canvas.drawCircle(cx, cy, r, paint);
                } else {
                    paint.setColor(0x26FFFFFF);
                    canvas.drawCircle(cx, cy, r, paint);
                }
            }
        }
    }
}
