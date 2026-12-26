// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.concurrent.atomic.AtomicLong;

/** iLite's Android home: the iOS system card, quick actions, and its public roadmap. */
public final class HomeActivity extends Activity {
    private static final int BG = 0xFF0B100D;
    private static final int CARD = 0xD91B261F;
    private static final int BORDER = 0x383D5947;
    private static final int WHITE = 0xFFF2F6F2;
    private static final int MUTED = 0xFF9AA99E;
    private static final int GREEN = 0xFF83C99A;
    private static final String PREFS = "ilite-home";
    private static final String ONBOARDING_DONE = "onboarding-done";
    private static final AtomicLong STORAGE_REQUEST = new AtomicLong();

    private GlowBackground glow;
    private LinearLayout content;
    private TextView storageText;
    private TextView systemStatus;
    private Thread storageWorker;
    private long storageRequest;
    private boolean onboarding;
    private int onboardingPage;
    private TextView onboardingNext;
    private ViewGroup root;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(AppLanguage.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window window = getWindow();
        window.setStatusBarColor(BG);
        window.setNavigationBarColor(BG);
        window.setBackgroundDrawableResource(R.color.home_background);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.getDecorView().setSystemUiVisibility(0);

        root = new FrameLayout(this);
        glow = new GlowBackground(this);
        root.addView(glow, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        onboarding = !getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(ONBOARDING_DONE, false);
        if (onboarding) showOnboarding();
        else showHome();
        if (!onboarding) UpdateCheck.onLaunch(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (glow != null) glow.start();
        refreshSystemCard();
    }

    @Override
    protected void onPause() {
        if (glow != null) glow.stop();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (storageWorker != null) storageWorker.interrupt();
        super.onDestroy();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int stroke, float radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private TextView text(CharSequence value, float size, int color, boolean bold) {
        TextView label = new TextView(this);
        label.setText(value);
        label.setTextSize(size);
        label.setTextColor(color);
        label.setLineSpacing(0, 1.16f);
        if (bold) label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return label;
    }

    private LinearLayout.LayoutParams margins(int width, int height, int top, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, height);
        lp.topMargin = dp(top);
        lp.bottomMargin = dp(bottom);
        return lp;
    }

    private void showHome() {
        onboarding = false;
        root.removeViews(1, root.getChildCount() - 1);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        content = column();
        int horizontal = dp(22);
        content.setPadding(horizontal, dp(24), horizontal, dp(32));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        addBrandHeader();
        addHero();
        addSystemCard();
        addQuickActions();
        addRoadmap();
        TextView footer = text(getString(R.string.home_footer), 12, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(26), 0, dp(8));
        content.addView(footer);
        animateEntrance();
        refreshSystemCard();
    }

    private void addBrandHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_launcher_foreground);
        mark.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        mark.setBackground(rounded(0xFF15231A, 0x555B986D, 18));
        header.addView(mark, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView name = text(getString(R.string.app_name), 22, WHITE, true);
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(-2, -2);
        nameLp.leftMargin = dp(12);
        header.addView(name, nameLp);
        View spacer = new View(this);
        header.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        TextView badge = text(getString(R.string.home_badge), 11, GREEN, true);
        badge.setPadding(dp(11), dp(7), dp(11), dp(7));
        badge.setBackground(rounded(0x332D7044, 0x4449855B, 22));
        header.addView(badge);
        content.addView(header);
    }

    private void addHero() {
        LinearLayout hero = column();
        hero.setPadding(dp(2), dp(40), dp(2), dp(12));
        TextView eyebrow = text(getString(R.string.home_eyebrow), 12, GREEN, true);
        eyebrow.setLetterSpacing(.08f);
        hero.addView(eyebrow);
        TextView title = text(getString(R.string.home_slogan), 36, WHITE, true);
        title.setLetterSpacing(-.045f);
        title.setPadding(0, dp(13), 0, 0);
        hero.addView(title);
        TextView detail = text(getString(R.string.home_intro), 15, MUTED, false);
        detail.setPadding(0, dp(12), 0, 0);
        hero.addView(detail);
        content.addView(hero, margins(-1, -2, 0, 20));
    }

    private void addSystemCard() {
        LinearLayout card = column();
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(rounded(CARD, BORDER, 24));
        card.setElevation(dp(8));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_ui_home_device);
        icon.setColorFilter(GREEN);
        icon.setPadding(dp(12), dp(12), dp(12), dp(12));
        icon.setBackground(rounded(0x332F7B58, 0, 16));
        top.addView(icon, new LinearLayout.LayoutParams(dp(52), dp(52)));

        LinearLayout names = column();
        TextView system = text(getString(R.string.home_system_name), 19, WHITE, true);
        TextView version = text(getString(R.string.home_system_version, Device.PHONE.version), 12, MUTED, false);
        names.addView(system);
        LinearLayout.LayoutParams versionLp = margins(-2, -2, 3, 0);
        names.addView(version, versionLp);
        LinearLayout.LayoutParams namesLp = new LinearLayout.LayoutParams(0, -2, 1);
        namesLp.leftMargin = dp(13);
        top.addView(names, namesLp);

        LinearLayout state = new LinearLayout(this);
        state.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(this);
        dot.setBackground(rounded(GREEN, 0, 50));
        state.addView(dot, new LinearLayout.LayoutParams(dp(7), dp(7)));
        systemStatus = text("", 11, GREEN, true);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(-2, -2);
        statusLp.leftMargin = dp(6);
        state.addView(systemStatus, statusLp);
        top.addView(state);
        card.addView(top);

        storageText = text(getString(R.string.home_storage_loading), 12, MUTED, false);
        storageText.setPadding(dp(2), dp(18), dp(2), dp(15));
        card.addView(storageText);

        TextView open = text(getString(R.string.home_open), 15, 0xFF07110A, true);
        open.setGravity(Gravity.CENTER);
        open.setMinHeight(dp(54));
        open.setBackground(rounded(GREEN, 0, 16));
        open.setElevation(dp(3));
        open.setOnClickListener(v -> openIos());
        open.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(.975f).scaleY(.975f).setDuration(90).start();
            } else if (event.getAction() == MotionEvent.ACTION_UP
                    || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
            }
            return false;
        });
        open.setHapticFeedbackEnabled(true);
        open.setContentDescription(getString(R.string.home_open_accessibility));
        card.addView(open);
        content.addView(card, margins(-1, -2, 0, 24));
    }

    private void addQuickActions() {
        TextView heading = text(getString(R.string.home_quick_actions), 14, WHITE, true);
        content.addView(heading, margins(-1, -2, 0, 12));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setOrientation(LinearLayout.HORIZONTAL);
        addAction(row, "⚙", R.string.home_settings, this::openSettings);
        addAction(row, "▤", R.string.home_storage, this::openStorage);
        addAction(row, "ⓘ", R.string.home_about, this::openAbout);
        addAction(row, "↗", R.string.home_updates, () ->
                UpdateCheck.open(this, getString(R.string.home_releases_url)));
        content.addView(row, margins(-1, -2, 0, 28));
    }

    private void addAction(LinearLayout row, String glyph, int labelRes, Runnable action) {
        LinearLayout item = column();
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(5), dp(12), dp(5), dp(12));
        item.setBackground(rounded(0x99151E18, 0x222F4435, 18));
        item.setOnClickListener(v -> {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
            action.run();
        });
        TextView symbol = text(glyph, 22, GREEN, false);
        symbol.setGravity(Gravity.CENTER);
        item.addView(symbol, new LinearLayout.LayoutParams(-1, dp(28)));
        TextView label = text(getString(labelRes), 10, WHITE, true);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine();
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setPadding(0, dp(6), 0, 0);
        item.addView(label, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(4);
        lp.rightMargin = dp(4);
        row.addView(item, lp);
    }

    private void addRoadmap() {
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(getString(R.string.home_roadmap_title), 17, WHITE, true);
        heading.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView link = text(getString(R.string.home_roadmap_link), 12, GREEN, true);
        heading.addView(link);
        content.addView(heading, margins(-1, -2, 0, 12));

        LinearLayout card = column();
        card.setPadding(dp(16), dp(4), dp(16), dp(4));
        card.setBackground(rounded(0xA617211A, BORDER, 20));
        roadmapRow(card, R.string.home_system_name, R.string.home_status_supported, true);
        View divider = new View(this);
        divider.setBackgroundColor(0x223D5947);
        card.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
        roadmapRow(card, R.string.home_visionos, R.string.home_status_progress, false);
        content.addView(card);
        card.setOnClickListener(v -> UpdateCheck.open(this, getString(R.string.home_repo_url)));
    }

    private void roadmapRow(LinearLayout parent, int systemRes, int statusRes, boolean supported) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(2), dp(13), dp(2), dp(13));
        TextView system = text(getString(systemRes), 14, WHITE, true);
        row.addView(system, new LinearLayout.LayoutParams(0, -2, 1));
        TextView status = text(getString(statusRes), 11, supported ? GREEN : MUTED, true);
        row.addView(status);
        parent.addView(row);
    }

    private void animateEntrance() {
        int i = 0;
        for (int n = 0; n < content.getChildCount(); n++) {
            View child = content.getChildAt(n);
            child.setAlpha(0f);
            child.setTranslationY(dp(16));
            child.animate().alpha(1f).translationY(0f)
                    .setStartDelay(i++ * 65L).setDuration(420)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f)).start();
        }
    }

    private void refreshSystemCard() {
        if (systemStatus == null || storageText == null) return;
        boolean installed = Device.PHONE.installed(this);
        boolean ready = installed && !Setup.needed(this);
        systemStatus.setText(getString(ready ? R.string.home_status_ready
                : installed ? R.string.home_status_setup : R.string.home_status_not_installed));
        storageText.setText(installed ? getString(R.string.home_storage_loading)
                : getString(R.string.home_storage_unavailable));
        if (installed) measureStorage();
    }

    private void measureStorage() {
        if (storageWorker != null && storageWorker.isAlive()) return;
        long request = STORAGE_REQUEST.incrementAndGet();
        storageRequest = request;
        File rootDir = Device.PHONE.home(this);
        storageWorker = new Thread(() -> {
            final long[] total = {0L};
            String result;
            try {
                Files.walkFileTree(rootDir.toPath(), new SimpleFileVisitor<java.nio.file.Path>() {
                    @Override
                    public FileVisitResult visitFile(java.nio.file.Path file, BasicFileAttributes attrs) {
                        if (Thread.currentThread().isInterrupted()) return FileVisitResult.TERMINATE;
                        if (attrs.isRegularFile()) {
                            long size = attrs.size();
                            total[0] = Long.MAX_VALUE - total[0] < size ? Long.MAX_VALUE : total[0] + size;
                        }
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult preVisitDirectory(java.nio.file.Path dir, BasicFileAttributes attrs) {
                        return Thread.currentThread().isInterrupted()
                                ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
                    }
                });
                result = getString(R.string.home_storage_used, Setup.bytes(total[0]));
            } catch (IOException | SecurityException e) {
                android.util.Log.w("iLite", "Could not measure installed iOS storage", e);
                result = getString(R.string.home_storage_error);
            }
            String shown = result;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed() && storageText != null && storageRequest == request)
                    storageText.setText(shown);
            });
        }, "ilite-storage-size");
        storageWorker.setDaemon(true);
        storageWorker.start();
    }

    private void showOnboarding() {
        onboarding = true;
        onboardingPage = 0;
        LinearLayout shell = column();
        shell.setGravity(Gravity.CENTER);
        shell.setPadding(dp(24), dp(30), dp(24), dp(24));
        SwipeFrame pagerFrame = new SwipeFrame(this);
        android.widget.ViewFlipper pager = new android.widget.ViewFlipper(this);
        for (int i = 0; i < 3; i++) pager.addView(onboardingSlide(i),
                new android.widget.ViewFlipper.LayoutParams(-1, -1));
        pagerFrame.addView(pager, new FrameLayout.LayoutParams(-1, -1));
        shell.addView(pagerFrame, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout indicators = new LinearLayout(this);
        indicators.setGravity(Gravity.CENTER);
        View[] dots = new View[3];
        for (int i = 0; i < dots.length; i++) {
            dots[i] = new View(this);
            dots[i].setBackground(rounded(i == 0 ? GREEN : 0x5578867B, 0, 50));
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(i == 0 ? 22 : 7), dp(7));
            dotLp.leftMargin = dp(4);
            dotLp.rightMargin = dp(4);
            indicators.addView(dots[i], dotLp);
        }
        shell.addView(indicators, margins(-1, dp(24), 0, 20));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        TextView skip = text(getString(R.string.home_onboarding_skip), 14, MUTED, true);
        skip.setGravity(Gravity.CENTER);
        skip.setOnClickListener(v -> finishOnboarding());
        buttons.addView(skip, new LinearLayout.LayoutParams(0, dp(52), 1));
        onboardingNext = text(getString(R.string.home_onboarding_next), 14, 0xFF07110A, true);
        onboardingNext.setGravity(Gravity.CENTER);
        onboardingNext.setBackground(rounded(GREEN, 0, 16));
        onboardingNext.setOnClickListener(v -> {
            if (onboardingPage == 2) finishOnboarding();
            else setOnboardingPage(pager, dots, onboardingPage + 1);
        });
        buttons.addView(onboardingNext, new LinearLayout.LayoutParams(0, dp(52), 2));
        shell.addView(buttons);
        root.addView(shell, new FrameLayout.LayoutParams(-1, -1));
        pagerFrame.setOnSwipe(direction -> setOnboardingPage(pager, dots, onboardingPage + direction));
    }

    private View onboardingSlide(int page) {
        LinearLayout slide = column();
        slide.setGravity(Gravity.CENTER);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_launcher_foreground);
        mark.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        mark.setBackground(rounded(0xFF15231A, 0x555B986D, 27));
        slide.addView(mark, new LinearLayout.LayoutParams(dp(92), dp(92)));
        TextView title = text(getString(page == 0 ? R.string.home_onboarding_title_1
                : page == 1 ? R.string.home_onboarding_title_2 : R.string.home_onboarding_title_3),
                28, WHITE, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(26), 0, 0);
        slide.addView(title);
        TextView body = text(getString(page == 0 ? R.string.home_onboarding_body_1
                : page == 1 ? R.string.home_onboarding_body_2 : R.string.home_onboarding_body_3),
                15, MUTED, false);
        body.setGravity(Gravity.CENTER);
        body.setPadding(dp(8), dp(13), dp(8), 0);
        slide.addView(body);
        return slide;
    }

    private void setOnboardingPage(android.widget.ViewFlipper pager, View[] dots, int page) {
        if (page < 0 || page > 2 || page == onboardingPage) return;
        pager.setInAnimation(this, page > onboardingPage ? R.anim.page_open_enter : R.anim.page_close_enter);
        pager.setOutAnimation(this, page > onboardingPage ? R.anim.page_close_exit : R.anim.page_open_exit);
        pager.setDisplayedChild(page);
        onboardingPage = page;
        if (onboardingNext != null)
            onboardingNext.setText(getString(page == 2 ? R.string.home_onboarding_done : R.string.home_onboarding_next));
        for (int i = 0; i < dots.length; i++) {
            ViewGroup.LayoutParams lp = dots[i].getLayoutParams();
            lp.width = dp(i == page ? 22 : 7);
            dots[i].setLayoutParams(lp);
            dots[i].setBackground(rounded(i == page ? GREEN : 0x5578867B, 0, 50));
        }
    }

    private void finishOnboarding() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(ONBOARDING_DONE, true).apply();
        showHome();
        UpdateCheck.onLaunch(this);
    }

    private void openIos() {
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(R.anim.page_open_enter, R.anim.page_close_exit);
    }

    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
        overridePendingTransition(R.anim.page_open_enter, R.anim.page_close_exit);
    }

    private void openAbout() {
        startActivity(new Intent(this, SettingsActivity.class).putExtra("page", "ABOUT"));
        overridePendingTransition(R.anim.page_open_enter, R.anim.page_close_exit);
    }

    private void openStorage() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.fromParts("package", getPackageName(), null)));
        } catch (android.content.ActivityNotFoundException e) {
            android.util.Log.w("iLite", "Android app storage settings are unavailable", e);
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
        overridePendingTransition(R.anim.page_open_enter, R.anim.page_close_exit);
    }

    private interface SwipeListener {
        void onSwipe(int direction);
    }

    private final class SwipeFrame extends FrameLayout {
        private float downX, downY;
        private SwipeListener listener;

        SwipeFrame(android.content.Context context) { super(context); }

        void setOnSwipe(SwipeListener callback) { listener = callback; }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                return false;
            }
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                float dx = event.getX() - downX, dy = event.getY() - downY;
                return Math.abs(dx) > dp(44) && Math.abs(dx) > Math.abs(dy) * 1.25f;
            }
            return false;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float dx = event.getX() - downX;
                if (Math.abs(dx) > dp(44) && listener != null) listener.onSwipe(dx < 0 ? 1 : -1);
                return true;
            }
            return true;
        }
    }

    private final class GlowBackground extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Runnable frame = new Runnable() {
            @Override public void run() {
                if (!running) return;
                invalidate();
                postDelayed(this, 90);
            }
        };
        private boolean running;

        GlowBackground(android.content.Context context) {
            super(context);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
            setBackgroundColor(BG);
        }

        void start() {
            if (running) return;
            running = true;
            removeCallbacks(frame);
            post(frame);
        }

        void stop() {
            running = false;
            removeCallbacks(frame);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float t = (SystemClock.uptimeMillis() % 18000L) / 18000f;
            float x = getWidth() * (.7f + .16f * (float) Math.sin(t * Math.PI * 2));
            float y = getHeight() * (.17f + .09f * (float) Math.cos(t * Math.PI * 2));
            float radius = Math.max(getWidth(), getHeight()) * .57f;
            paint.setShader(new RadialGradient(x, y, radius,
                    new int[]{0x302F7B58, 0x102F7B58, Color.TRANSPARENT},
                    new float[]{0f, .42f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
            float x2 = getWidth() * (.14f + .07f * (float) Math.cos(t * Math.PI * 2));
            paint.setShader(new RadialGradient(x2, getHeight() * .72f, radius * .58f,
                    new int[]{0x1E42644B, Color.TRANSPARENT},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
            paint.setShader(null);
        }
    }
}
