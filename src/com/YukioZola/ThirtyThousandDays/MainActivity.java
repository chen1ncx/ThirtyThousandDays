package com.YukioZola.ThirtyThousandDays;

import android.animation.ValueAnimator;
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

        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        root.setHapticFeedbackEnabled(false);
        root.setSoundEffectsEnabled(false);
        setContentView(root);

        if (pendingNav == 13) {
            pendingNav = 0;
            buildDevice();
            return;
        }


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

    int glass(int color, float dark, float alpha) {
        int r = (int) (Color.red(color) * dark);
        int g = (int) (Color.green(color) * dark);
        int b = (int) (Color.blue(color) * dark);
        return Color.argb((int) (255 * alpha), r, g, b);
    }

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

    void add(ViewGroup parent, View v, int hDp, int topDp) {
        parent.addView(v, lp(ViewGroup.LayoutParams.MATCH_PARENT, hDp, topDp));
    }

    void tap(View v, Runnable r) {
        v.setClickable(true);
        v.setOnClickListener(x -> r.run());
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

        final LinearLayout cdCard = column();
        cdCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        cdCard.setBackground(round(CARD, 18));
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
        add(col, hero, -1, 10);
        add(col, stageCard, -1, 8);
        add(col, gridCard, -1, 8);
        add(col, statsCard, -1, 8);
        add(col, cdCard, -1, 8);
        add(col, foot, -1, 12);
        add(col, new View(this), dp(2), 0);

        sv.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv);

        ScrollBar scrollBar = new ScrollBar(sv);
        FrameLayout.LayoutParams sbLp = new FrameLayout.LayoutParams(dp(4), dp(82));
        sbLp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        sbLp.rightMargin = roundScreen ? Math.round(getResources().getDisplayMetrics().widthPixels * 0.055f) : dp(4);
        root.addView(scrollBar, sbLp);
        scrollBar.setTranslationY(dp(14));

        if (keepScrollY >= 0) {
            final int target = keepScrollY;
            keepScrollY = -1;
            sv.post(() -> sv.scrollTo(0, target));
        }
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
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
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

    @Override
    protected void attachBaseContext(Context base) {
        try {
            float sc = base.getSharedPreferences("days3w", MODE_PRIVATE).getFloat("uiScale", 1f);
            if (sc != 1f) {
                Configuration c = new Configuration(base.getResources().getConfiguration());
                c.densityDpi = Math.round(c.densityDpi * sc);
                base = base.createConfigurationContext(c);
            }
        } catch (Exception ignored) {
        }
        super.attachBaseContext(base);
    }

    void buildSettings() {
        nav = 1;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("设置", "完成", this::buildMain));
        View listView;
        final ScrollBar[] sbHolder = {null};
        if (roundScreen) {
            ScalingList sl = new ScalingList();
            sl.addView(rowItem("修改生日日期", this::buildPicker), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(53)));
            sl.addView(rowItem("设备与交互", this::buildDevice), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(53)));
            sl.addView(rowItem("检查更新", this::buildUpdate), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(53)));
            sl.addView(rowItem("主题色", this::buildThemes), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(53)));
            sl.addView(rowItem("成就", this::buildAchievements), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(53)));
            sl.addView(rowItem("赞赏", () -> {
                unlockAch("donate");
                buildDonate();
            }), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(53)));
            sl.addView(rowItem("关于", this::buildAbout), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(53)));
            listView = sl;
            final ScrollBar sb = new ScrollBar(sl);
            sl.indicator = sb;
            sbHolder[0] = sb;
            final ScalingList slRef = sl;
            final FrameLayout.LayoutParams sbLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            root.addView(sb, sbLp);
        } else {
            ScrollView sc = new ScrollView(this);
            sc.setVerticalScrollBarEnabled(false);
            sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
            LinearLayout list = column();
            list.addView(rowItem("修改生日日期", this::buildPicker), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(53), 6));
            list.addView(rowItem("设备与交互", this::buildDevice), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(53), 6));
            list.addView(rowItem("检查更新", this::buildUpdate), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(53), 6));
            list.addView(rowItem("主题色", this::buildThemes), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(53), 6));
            list.addView(rowItem("成就", this::buildAchievements), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(53), 6));
            list.addView(rowItem("赞赏", () -> {
                unlockAch("donate");
                buildDonate();
            }), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(53), 6));
            list.addView(rowItem("关于", this::buildAbout), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(53), 6));
            sc.addView(list);
            listView = sc;
            final ScrollBar sb2 = new ScrollBar(sc);
            sbHolder[0] = sb2;
            root.addView(sb2, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            sc.getViewTreeObserver().addOnScrollChangedListener(sb2::bump);
        }
        col.addView(listView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (sbHolder[0] != null) root.bringChildToFront(sbHolder[0]);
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
        list.addView(rowItem("切换屏幕形状", this::buildShape), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(53), 6));
        list.addView(scaleRow(), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(53), 6));
        sc.addView(list);
        col.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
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
        prefs.edit().putFloat("uiScale", v).apply();
        pendingNav = 13;
        recreate();
    }

    void buildThemes() {
        nav = 2;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(12), sidePad(), 0);
        col.addView(head("主题色", "返回", this::buildSettings));
        View topSpace = new View(this);
        col.addView(topSpace, new LinearLayout.LayoutParams(1, 0, 1f));
        PaletteView pv = new PaletteView();
        col.addView(pv, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(128), 0));
        View bottomSpace = new View(this);
        col.addView(bottomSpace, new LinearLayout.LayoutParams(1, 0, 1f));
        root.addView(col);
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
                + "完整源码与许可文件：\ngithub.com/chen1ncx/ThirtyThousandDays", 8.5f, 0xFFBFC5D2, false);
        third.setLineSpacing(dp(2), 1f);
        body.addView(third, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 6));
        body.addView(new View(this), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(16), 0));

        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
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
            p.setTextSize(sp(10));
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
                c.drawText(String.valueOf(d), cx, cy + sp(3.6f), p);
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
    }

    void buildCountdownAdd() {
        nav = 11;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head("新倒数日", "返回", this::buildMain));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body = column();

        final EditText et = new EditText(this);
        et.setHint("名称（可不填）");
        et.setSingleLine(true);
        et.setTextSize(11);
        et.setTextColor(TEXT);
        et.setHintTextColor(MUTED);
        et.setBackground(round(CARD, 14));
        et.setPadding(dp(12), dp(5), dp(12), dp(5));
        body.addView(et, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));

        final int[] d = {LocalDate.now().getYear(), LocalDate.now().getMonthValue(), LocalDate.now().getDayOfMonth()};
        final TextView tvY = tv(d[0] + " 年", 16, TEXT, true);
        final TextView tvM = tv(d[1] + " 月", 16, TEXT, true);
        final TextView tvD = tv(d[2] + " 日", 16, TEXT, true);

        body.addView(pickerRow("年", tvY,
                () -> { d[0] = Math.max(2000, d[0] - 1); tvY.setText(d[0] + " 年"); },
                () -> { d[0] = Math.min(2100, d[0] + 1); tvY.setText(d[0] + " 年"); }),
                lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(42), 6));
        body.addView(pickerRow("月", tvM,
                () -> { d[1] = d[1] == 1 ? 12 : d[1] - 1; tvM.setText(d[1] + " 月"); },
                () -> { d[1] = d[1] == 12 ? 1 : d[1] + 1; tvM.setText(d[1] + " 月"); }),
                lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(42), 6));
        body.addView(pickerRow("日", tvD,
                () -> {
                    int maxD = LocalDate.of(d[0], d[1], 1).lengthOfMonth();
                    d[2] = d[2] <= 1 ? maxD : d[2] - 1;
                    tvD.setText(d[2] + " 日");
                },
                () -> {
                    int maxD = LocalDate.of(d[0], d[1], 1).lengthOfMonth();
                    d[2] = d[2] >= maxD ? 1 : d[2] + 1;
                    tvD.setText(d[2] + " 日");
                }),
                lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(42), 6));

        TextView save = tv("添加", 13, ON_PRIMARY, true);
        save.setGravity(Gravity.CENTER);
        save.setBackground(round(pal.primary, 100));
        tap(save, () -> {
            int day = Math.min(d[2], LocalDate.of(d[0], d[1], 1).lengthOfMonth());
            String name = et.getText().toString().trim();
            if (name.isEmpty()) name = "倒数日";
            JSONArray a = countdowns();
            try {
                JSONObject o = new JSONObject();
                o.put("name", name);
                o.put("date", LocalDate.of(d[0], d[1], day).toString());
                a.put(o);
                saveCountdowns(a);
            } catch (Exception ignored) {
            }
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(et.getWindowToken(), 0);
            buildMain();
        });
        body.addView(save, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(40), 12));

        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    void buildDiaryEdit(final LocalDate day) {
        nav = 12;
        root.removeAllViews();
        LinearLayout col = column();
        col.setPadding(sidePad(), topPad(8), sidePad(), 0);
        col.addView(head(day.getMonthValue() + " 月 " + day.getDayOfMonth() + " 日", "返回", () -> buildHistory(day)));

        final EditText et = new EditText(this);
        et.setText(diaryOf(day));
        et.setHint("今天发生了什么？");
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
        rowBtns.addView(save, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));
        col.addView(rowBtns, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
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

        col.addView(cur, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 16));
        col.addView(status, lp(ViewGroup.LayoutParams.MATCH_PARENT, -1, 8));
        col.addView(prog, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(6), 10));
        col.addView(btn, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(38), 14));
        root.addView(col);

        checkUpdate(status, btn, prog);
    }

    static final String[] ACH_IDS = {"longevity", "developer", "persist", "diary", "donate", "update"};
    static final String[] ACH_NAMES = {"寿比南山", "试图打开开发者", "坚持不懈", "今天结束了", "富二代", "发现新功能"};
    static final String[] ACH_DESC = {"人生超过 30000 天时解锁", "连续点击关于页图标 5 次", "连续点击关于页图标 10 下", "写下第一篇今日小日记", "点开赞赏页时解锁", "第一次更新应用后解锁"};
    int iconTaps = 0;
    long iconTapAt = 0;

    boolean hasAch(String id) {
        return prefs.getBoolean("ach_" + id, false);
    }

    void showAchievement(String name) {
        final FrameLayout host = (FrameLayout) getWindow().getDecorView();
        final LinearLayout pill = row();
        pill.setBackground(round(0xFF20242C, 100));
        pill.setPadding(dp(11), dp(6), dp(13), dp(6));

        TextView label = tv("成就达成", 8, pal.primary, true);
        TextView title = tv(name, 10.5f, TEXT, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.leftMargin = dp(8);
        pill.addView(label);
        pill.addView(title, tp);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.RIGHT;
        lp.topMargin = dp(8);
        lp.rightMargin = dp(8);
        host.addView(pill, lp);

        pill.post(() -> {
            final float out = pill.getWidth() + dp(16);
            pill.setTranslationX(out);
            pill.setAlpha(0f);
            pill.animate().translationX(0f).alpha(1f).setDuration(260)
                    .setInterpolator(new DecelerateInterpolator(1.6f))
                    .withEndAction(() -> pill.postDelayed(() ->
                            pill.animate().translationX(out).alpha(0f).setDuration(220)
                                    .setInterpolator(new AccelerateInterpolator())
                                    .withEndAction(() -> host.removeView(pill)).start(), 2300)).start();
        });
    }

    void unlockAch(String id) {
        if (hasAch(id)) return;
        prefs.edit().putBoolean("ach_" + id, true)
                .putLong("ach_" + id + "_at", System.currentTimeMillis()).apply();
        showAchievement(ACH_NAMES[java.util.Arrays.asList(ACH_IDS).indexOf(id)]);
        if (nav == 15) buildAchievements();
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

    void checkUpdate(final TextView status, final TextView btn, final Bar prog) {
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
            if (n >= 10) {
                iconTaps = 0;
                unlockAch("persist");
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
        col.addView(rowItem("开放源代码许可", this::buildLicenses), lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(44), 12));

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

            if (sl != null) {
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
            float diameter = Math.max(w, h);
            float usableHalf = diameter / 2f - padPx;
            float sweep = (float) Math.toDegrees(2 * Math.asin(Math.min(1, (heightPx / 2f) / usableHalf)));

            float arcW = diameter - 2 * padPx - widthPx;
            float left = w - diameter + padPx + widthPx / 2f;
            float top = (h - diameter) / 2f + padPx + widthPx / 2f;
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
