package com.YukioZola.ThirtyThousandDays;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.util.Log;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;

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

        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        setContentView(root);


        int shape = prefs.getInt("shape", 0);
        roundScreen = shape == 1 || (shape == 0 && detectedRound());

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

    int dp(float v) {
        return Math.round(v * density);
    }

    float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }

    TextView tv(String s, float sizeSp, int color, boolean medium) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        t.setTextColor(color);
        if (medium) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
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

    void add(LinearLayout parent, View v, int hDp, int topDp) {
        parent.addView(v, lp(ViewGroup.LayoutParams.MATCH_PARENT, hDp, topDp));
    }

    void tap(View v, Runnable r) {
        v.setClickable(true);
        v.setOnClickListener(x -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            r.run();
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

    void buildMain() {
        nav = 0;
        lastDay = dayNumber();
        root.removeAllViews();
        BounceScrollView sv = new BounceScrollView();
        sv.setVerticalScrollBarEnabled(false);

        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(10), sidePad(), dp(26));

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

        // stage card
        LinearLayout stageCard = column();
        stageCard.setPadding(dp(14), dp(12), dp(14), dp(13));
        stageCard.setBackground(round(CARD, 22));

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
        gridCard.setBackground(round(CARD, 22));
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
        statsCard.setBackground(round(CARD, 18));
        statsCard.addView(statRow("还剩", Math.max(0, remain) + " 天", 0));
        statsCard.addView(statRow("距生日", toBirthday() + " 天", 7));

        TextView foot = tv(QUOTES[quoteIdx], 8, MUTED, false);
        foot.setGravity(Gravity.CENTER);

        col.addView(head);
        add(col, hero, -1, 10);
        add(col, stageCard, -1, 8);
        add(col, gridCard, -1, 8);
        add(col, statsCard, -1, 8);
        add(col, foot, -1, 12);

        sv.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv);

        ScrollBar scrollBar = new ScrollBar(sv);
        FrameLayout.LayoutParams sbLp = new FrameLayout.LayoutParams(dp(4), dp(82));
        sbLp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        sbLp.rightMargin = roundScreen ? Math.round(getResources().getDisplayMetrics().widthPixels * 0.055f) : dp(4);
        root.addView(scrollBar, sbLp);
        scrollBar.setTranslationY(dp(14));
        sv.getViewTreeObserver().addOnScrollChangedListener(scrollBar::invalidate);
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
        col.setPadding(sidePad(), topPad(8), sidePad(), dp(10));
        col.addView(head("屏幕形状", "返回", this::buildSettings));

        int mode = prefs.getInt("shape", 0);
        col.addView(shapeOption(detected ? "自动（检测到圆屏）" : "自动（检测到方屏）", mode == 0, 0),
                lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(40), 12));
        col.addView(shapeOption("圆屏", mode == 1, 1), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(40), 6));
        col.addView(shapeOption("方屏", mode == 2, 2), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(40), 6));
        root.addView(col);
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
            roundScreen = mode == 1 || (mode == 0 && detectedRound());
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
        col.setPadding(sidePad(), topPad(8), sidePad(), dp(12));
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

    View rowItem(String label, Runnable action) {
        LinearLayout r = row();
        r.setBackground(round(CARD, 20));
        r.setPadding(dp(15), 0, dp(14), 0);
        TextView t = tv(label, 13, TEXT, true);
        TextView chev = tv("\u203a", 18, MUTED, false);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(t);
        r.addView(chev);
        tap(r, action);
        return r;
    }

    void buildSettings() {
        nav = 1;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), dp(6));
        col.addView(head("设置", "完成", this::buildMain));
        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout list = column();
        list.addView(rowItem("修改生日日期", this::buildPicker), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(38), 8));
        list.addView(rowItem("切换屏幕形状", this::buildShape), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(38), 4));
        list.addView(rowItem("检查更新", this::buildUpdate), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(38), 4));
        list.addView(rowItem("赞赏", this::buildDonate), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(38), 4));
        list.addView(rowItem("主题色", this::buildThemes), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(38), 4));
        list.addView(rowItem("关于", this::buildAbout), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(38), 4));
        sc.addView(list);
        col.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    void buildThemes() {
        nav = 2;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(12), sidePad(), dp(8));
        col.addView(head("主题色", "返回", this::buildSettings));
        View topSpace = new View(this);
        col.addView(topSpace, new LinearLayout.LayoutParams(1, 0, 1f));
        PaletteView pv = new PaletteView();
        col.addView(pv, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(128), 0));
        View bottomSpace = new View(this);
        col.addView(bottomSpace, new LinearLayout.LayoutParams(1, 0, 1f));
        root.addView(col);
    }

    void buildDonate() {
        nav = 7;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), dp(12));
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(head("赞赏", "返回", this::buildSettings));

        TextView l1 = tv("赞助开发者", 13, TEXT, true);
        l1.setGravity(Gravity.CENTER);
        TextView l2 = tv("打赏多少随意", 10, pal.primary, true);
        l2.setGravity(Gravity.CENTER);
        TextView l3 = tv("你的支持会用于继续维护这个应用", 8, MUTED, false);
        l3.setGravity(Gravity.CENTER);

        ImageView qr = new ImageView(this);
        qr.setImageResource(R.drawable.donate_qr);
        qr.setBackground(round(0xFFFFFFFF, 10));
        qr.setPadding(dp(4), dp(4), dp(4), dp(4));

        col.addView(l1, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 10));
        col.addView(l2, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));
        col.addView(qr, lp(dp(96), dp(96), 10));
        col.addView(l3, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        root.addView(col);
    }

    void buildUpdate() {
        nav = 8;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), dp(12));
        col.addView(head("检查更新", "返回", this::buildSettings));

        TextView cur = tv("当前版本 " + versionName(), 10, MUTED, false);
        TextView status = tv("正在检查…", 11, TEXT, true);
        status.setGravity(Gravity.CENTER);
        TextView btn = tv("下载并安装", 12, ON_PRIMARY, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(round(pal.primary, 100));
        btn.setVisibility(View.GONE);
        tap(btn, () -> btn.setEnabled(true));

        col.addView(cur, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 16));
        col.addView(status, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        col.addView(btn, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(38), 14));
        root.addView(col);

        checkUpdate(status, btn);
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

    void checkUpdate(final TextView status, final TextView btn) {
        new Thread(() -> {
            String tag = null, url = null, err = null;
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
                    JSONArray assets = o.optJSONArray("assets");
                    if (assets != null && assets.length() > 0) {
                        url = assets.getJSONObject(0).optString("browser_download_url", null);
                    }
                }
            } catch (Exception e) {
                err = e.getClass().getSimpleName();
            }
            Log.d("3WU", "tag=" + tag + " url=" + url + " err=" + err);
            final String ftag = tag, furl = url, ferr = err;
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
                if (cmpVersion(latest, versionName()) > 0 && furl != null) {
                    status.setText("发现新版本 " + latest);
                    btn.setVisibility(View.VISIBLE);
                    final String u = furl;
                    btn.setOnClickListener(v -> downloadAndInstall(u));
                } else {
                    status.setText("已是最新版本 " + versionName());
                }
            });
        }).start();
    }

    void downloadAndInstall(final String url) {
        Toast.makeText(this, "下载中…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                PackageInstaller pi = getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams p =
                        new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                int id = pi.createSession(p);
                PackageInstaller.Session session = pi.openSession(id);
                try (InputStream in = new URL(url).openStream();
                     OutputStream out = session.openWrite("base.apk", 0, -1)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    session.fsync(out);
                }
                Intent i = new Intent(this, InstallReceiver.class);
                PendingIntent pend = PendingIntent.getBroadcast(this, id, i, PendingIntent.FLAG_UPDATE_CURRENT);
                session.commit(pend.getIntentSender());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "下载失败：" + e.getClass().getSimpleName(),
                        Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    void buildAbout() {
        nav = 3;
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), dp(10));
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(head("关于", "返回", this::buildSettings));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher);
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

        sv.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv);
    }

    @Override
    public void onBackPressed() {
        if (nav == 1) buildMain();
        else if (nav == 2 || nav == 3) buildSettings();
        else if (nav == 4 && birth != null) buildSettings();
        else if (nav == 5) buildSettings();
        else if (nav == 7 || nav == 8) buildSettings();
        else if (nav == 6) buildMain();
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

    class ScrollBar extends View {
        final ScrollView sv;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rect = new RectF();
        float shownPos = -1f, velocity = 0f;

        ScrollBar(ScrollView sv) {
            super(MainActivity.this);
            this.sv = sv;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            View child = sv.getChildAt(0);
            if (child == null) return;
            int content = child.getHeight();
            int viewport = sv.getHeight();
            if (viewport <= 0 || content <= viewport) return;

            float w = getWidth(), h = getHeight(), r = w / 2f;
            float thumbH = dp(26);
            float maxScroll = content - viewport;
            float target = maxScroll <= 0 ? 0 : Math.min(1f, Math.max(0f, sv.getScrollY() / maxScroll));
            if (shownPos < 0) shownPos = target;
            velocity += (target - shownPos) * 0.30f;
            velocity *= 0.58f;
            shownPos += velocity;
            if (Math.abs(target - shownPos) > 0.0004f || Math.abs(velocity) > 0.0004f) {
                postInvalidateOnAnimation();
            } else {
                shownPos = target;
                velocity = 0f;
            }
            float pos = Math.min(1f, Math.max(0f, shownPos));
            float top = (h - thumbH) * pos;

            p.setColor(0x26FFFFFF);
            rect.set(0, 0, w, h);
            canvas.drawRoundRect(rect, r, r, p);

            p.setColor(pal.primary);
            rect.set(0, top, w, top + thumbH);
            canvas.drawRoundRect(rect, r, r, p);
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
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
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
