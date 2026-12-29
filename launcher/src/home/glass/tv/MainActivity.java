package home.glass.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.*;
import android.animation.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.*;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.*;

/** TV home screen: square app icons in pages of 2x8, greeting, and a glass dock. */
public class MainActivity extends Activity {
    private static final int COLS = 8, PAGE_DP = 300;
    // Accent and ink colours
    private static final int LIME = 0xFFA3E635, INK = 0xFF09090B;

    private FrameLayout root;
    private ImageView background;
    private TextView timeView, dateView, helloView;
    private ImageView shimmer;
    private final List<Animator> flow = new ArrayList<>();
    private ScrollView scroll;
    private LinearLayout pages, dots, dock;
    private final List<View> cells = new ArrayList<>();
    private final List<View> dockItems = new ArrayList<>();
    private String signature = "";
    private View lastCell;

    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { updateClock(); }
    };

    /** Redraws the grid as soon as an app is installed or removed. */
    private final BroadcastReceiver packages = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { buildGrid(); }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        background = new ImageView(this);
        background.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(background, new FrameLayout.LayoutParams(-1, -1));
        shimmer = new ImageView(this);
        shimmer.setScaleType(ImageView.ScaleType.CENTER_CROP);
        shimmer.setAlpha(0f);
        root.addView(shimmer, new FrameLayout.LayoutParams(-1, -1));

        Typeface heavy = Typeface.createFromAsset(getAssets(), "barlow.ttf");
        LinearLayout clock = new LinearLayout(this);
        clock.setOrientation(LinearLayout.VERTICAL);
        timeView = text(50, heavy, Color.WHITE);
        timeView.setIncludeFontPadding(false);
        clock.addView(timeView);
        dateView = text(16, heavy, LIME);
        dateView.setAllCaps(true);
        dateView.setLetterSpacing(0.08f);
        clock.addView(dateView);
        put(clock, -2, -2, Gravity.TOP | Gravity.START, 64, 24, 0, 0);

        LinearLayout who = new LinearLayout(this);
        who.setGravity(Gravity.CENTER_VERTICAL);
        helloView = text(23, heavy, Color.WHITE);
        helloView.setAllCaps(true);
        who.addView(helloView);
        TextView avatar = text(13, Typeface.DEFAULT_BOLD, INK);
        String owner = getString(R.string.owner_name).trim();
        avatar.setText(owner.isEmpty() ? "" : owner.substring(0, 1).toUpperCase());
        avatar.setVisibility(owner.isEmpty() ? View.GONE : View.VISIBLE);
        avatar.setGravity(Gravity.CENTER);
        GradientDrawable av = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFFD9F99D, LIME});
        av.setShape(GradientDrawable.OVAL);
        avatar.setBackground(av);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(dp(31), dp(31));
        ap.leftMargin = dp(13);
        who.addView(avatar, ap);
        put(who, -2, -2, Gravity.TOP | Gravity.END, 0, 41, 64, 0);

        scroll = new ScrollView(this) {
            // Paging is done by us; stop the framework from nudging the scroll on focus.
            @Override protected int computeScrollDeltaToGetChildRectOnScreen(Rect r) { return 0; }
        };
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        pages = new LinearLayout(this);
        pages.setOrientation(LinearLayout.VERTICAL);
        pages.setClipChildren(false);
        pages.setClipToPadding(false);
        pages.setPadding(dp(8), 0, dp(8), 0);
        scroll.addView(pages, new FrameLayout.LayoutParams(-1, -2));
        put(scroll, -1, dp(PAGE_DP), Gravity.TOP, 48, 115, 48, 0);

        dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.VERTICAL);
        put(dots, -2, -2, Gravity.CENTER_VERTICAL | Gravity.END, 0, 0, 22, 0);

        dock = new LinearLayout(this);
        dock.setPadding(dp(4), dp(4), dp(4), dp(4));
        dock.setClipChildren(false);
        dock.setClipToPadding(false);
        dock.setBackground(new Pill(false, getResources().getDisplayMetrics().density));
        put(dock, -2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, 0, 0, 24);

        addDock(5, getString(R.string.home), v -> { if (!cells.isEmpty()) cells.get(0).requestFocus(); });
        addDock(1, getString(R.string.wifi), v -> open(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        addDock(2, getString(R.string.settings), v -> open(new Intent(Settings.ACTION_SETTINGS)));
        addDock(3, getString(R.string.wallpaper), v -> nextWallpaper());
        addDock(4, getString(R.string.store), v -> openStore());

        setContentView(root);
        paintDock();
        showWallpaper();

        IntentFilter pf = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        pf.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pf.addDataScheme("package");
        registerReceiver(packages, pf);
    }

    @Override protected void onDestroy() {
        unregisterReceiver(packages);
        super.onDestroy();
    }

    @Override protected void onResume() {
        super.onResume();
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(tick, f);
        updateClock();
        buildGrid();
        playIntro();
        startFlow();
    }

    /** Icons rise into place one after another. */
    private void playIntro() {
        for (int i = 0; i < cells.size(); i++) {
            View v = cells.get(i);
            v.animate().cancel();
            v.setAlpha(0f);
            v.setTranslationY(dp(28));
            v.animate().alpha(1f).translationY(0).setStartDelay(Math.min(i, 16) * 45L).setDuration(320)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(2f)).start();
        }
    }

    @Override protected void onPause() {
        super.onPause();
        stopFlow();
        unregisterReceiver(tick);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (!cells.isEmpty()) cells.get(0).requestFocus();
        playIntro();
    }

    @Override public void onBackPressed() {
        if (!cells.isEmpty()) cells.get(0).requestFocus();
    }

    // ------------------------------------------------------------ apps

    private void buildGrid() {
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        Map<String, ResolveInfo> apps = new HashMap<>();
        for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
            String p = ri.activityInfo.packageName;
            if (!p.equals(getPackageName()) && !inDock(p) && !apps.containsKey(p)) apps.put(p, ri);
        }
        List<ResolveInfo> list = new ArrayList<>(apps.values());
        list.sort((a, b) -> rank(a) != rank(b) ? rank(a) - rank(b)
                : label(a).compareToIgnoreCase(label(b)));
        StringBuilder sig = new StringBuilder();
        for (ResolveInfo ri : list) sig.append(ri.activityInfo.packageName).append(';');
        if (sig.toString().equals(signature)) return;
        signature = sig.toString();

        pages.removeAllViews();
        cells.clear();
        lastCell = null;
        LinearLayout row = null;
        for (int i = 0; i < list.size(); i++) {
            if (i % COLS == 0) {
                row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setClipChildren(false);
                pages.addView(row, new LinearLayout.LayoutParams(-1, dp(PAGE_DP / 2)));
            }
            row.addView(cell(list.get(i), i), new LinearLayout.LayoutParams(dp(106), dp(122)));
        }
        int rows = (list.size() + COLS - 1) / COLS;
        if (rows % 2 != 0) pages.addView(new View(this), new LinearLayout.LayoutParams(-1, dp(PAGE_DP / 2)));
        wireFocus();
        showDots((rows + 1) / 2, 0);
        scroll.scrollTo(0, 0);
        if (!cells.isEmpty()) cells.get(0).requestFocus();
    }

    /** Play Store and Settings already sit in the bottom menu. */
    private static boolean inDock(String pkg) {
        return pkg.equals("com.android.vending") || pkg.equals("com.android.tv.settings");
    }

    /** Streaming favourites first, everything else alphabetically, system tools last. */
    private int rank(ResolveInfo ri) {
        String[] first = {"com.netflix.ninja", "com.google.android.youtube.tv", "com.amazon.amazonvideo.livingroom",
                "com.disney.disneyplus", "com.wbd.stream"};
        String p = ri.activityInfo.packageName;
        for (int i = 0; i < first.length; i++) if (first[i].equals(p)) return i;
        return p.equals("com.android.vending") || p.contains("settings") ? 100 : 50;
    }

    private String label(ResolveInfo ri) {
        return String.valueOf(ri.loadLabel(getPackageManager()));
    }

    private View cell(ResolveInfo ri, int index) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(3), dp(18), dp(3), dp(4));
        box.setClipToPadding(false); // lets the selected icon grow past the padding
        box.setClipChildren(false);
        box.setId(View.generateViewId());
        box.setFocusable(true);
        box.setClickable(true);

        ImageView icon = new ImageView(this);
        icon.setImageBitmap(liquidGlass(renderIcon(ri.activityInfo)));
        icon.setElevation(dp(6));
        icon.setOutlineProvider(rounded(15));
        box.addView(icon, new LinearLayout.LayoutParams(dp(64), dp(64)));

        TextView name = text(11, Typeface.DEFAULT, 0xE6FFFFFF);
        name.setText(label(ri));
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = dp(9);
        box.addView(name, np);

        ComponentName target = new ComponentName(ri.activityInfo.packageName, ri.activityInfo.name);
        box.setOnClickListener(v -> open(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER).setComponent(target)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)));
        // Hold OK (or press Menu) for the app's options.
        box.setOnLongClickListener(v -> { showAppMenu(ri); return true; });
        box.setOnKeyListener((v, code, e) -> {
            if (code != KeyEvent.KEYCODE_MENU || e.getAction() != KeyEvent.ACTION_UP) return false;
            showAppMenu(ri);
            return true;
        });
        box.setOnFocusChangeListener((v, has) -> {
            v.setBackground(has ? new Glow(dp(50), dp(56)) : null);
            icon.animate().scaleX(has ? 1.2f : 1f).scaleY(has ? 1.2f : 1f).setDuration(260)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start();
            name.setTextColor(has ? LIME : 0xE6FFFFFF);
            if (!has) return;
            lastCell = v;
            int page = index / (COLS * 2);
            scroll.smoothScrollTo(0, page * dp(PAGE_DP));
            showDots(dots.getChildCount(), page);
            for (View d : dockItems) d.setNextFocusUpId(v.getId());
        });
        cells.add(box);
        return box;
    }

    private void showAppMenu(ResolveInfo ri) {
        String pkg = ri.activityInfo.packageName;
        // Preinstalled apps cannot be removed; their info page offers disabling instead.
        boolean system = (ri.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        String[] items = system ? new String[]{getString(R.string.open), getString(R.string.app_info)}
                : new String[]{getString(R.string.open), getString(R.string.app_info), getString(R.string.uninstall)};
        new AlertDialog.Builder(this).setTitle(label(ri)).setItems(items, (d, which) -> {
            Uri uri = Uri.fromParts("package", pkg, null);
            if (which == 0) {
                Intent i = getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
                if (i != null) open(i);
            } else if (which == 1) {
                open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri));
            } else {
                open(new Intent(Intent.ACTION_DELETE, uri)); // Android asks for confirmation
            }
        }).show();
    }

    private void wireFocus() {
        int n = cells.size();
        if (n == 0) return;
        int lastRow = (n - 1) / COLS;
        int dockId = dockItems.get(dockItems.size() / 2).getId();
        for (int i = 0; i < n; i++) {
            View c = cells.get(i);
            int row = i / COLS, col = i % COLS;
            c.setNextFocusLeftId(col == 0 ? c.getId() : cells.get(i - 1).getId());
            c.setNextFocusRightId(col == COLS - 1 || i == n - 1 ? c.getId() : cells.get(i + 1).getId());
            c.setNextFocusUpId(row == 0 ? c.getId() : cells.get(i - COLS).getId());
            c.setNextFocusDownId(i + COLS < n ? cells.get(i + COLS).getId()
                    : row < lastRow ? cells.get(n - 1).getId() : dockId);
        }
        for (View d : dockItems) d.setNextFocusUpId(cells.get(0).getId());
    }

    private void showDots(int count, int current) {
        dots.removeAllViews();
        if (count < 2) return;
        for (int i = 0; i < count; i++) {
            View d = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(i == current ? LIME : 0x66FFFFFF);
            d.setBackground(g);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(6), dp(6));
            p.topMargin = dp(8);
            dots.addView(d, p);
        }
    }

    /** Every app gets the same rounded square, whatever shape its artwork is. */
    private Bitmap renderIcon(ActivityInfo ai) {
        PackageManager pm = getPackageManager();
        int s = 192;
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Path clip = new Path();
        clip.addRoundRect(0, 0, s, s, 45, 45, Path.Direction.CW);
        c.clipPath(clip);
        Drawable icon = ai.loadIcon(pm);
        Drawable banner = ai.loadBanner(pm);
        if (banner == null) banner = ai.applicationInfo.loadBanner(pm);
        if (icon instanceof AdaptiveIconDrawable && !ai.packageName.equals("com.google.android.videos")) {
            AdaptiveIconDrawable a = (AdaptiveIconDrawable) icon;
            c.drawColor(Color.WHITE);
            for (Drawable layer : new Drawable[]{a.getBackground(), a.getForeground()}) {
                if (layer == null) continue;
                layer.setBounds(-s / 4, -s / 4, s + s / 4, s + s / 4);
                layer.draw(c);
            }
            return out;
        }
        // Play Movies ships the stock Android robot as its icon; its banner is the real artwork.
        boolean useBanner = banner != null && (icon == null || ai.packageName.equals("com.google.android.videos"));
        Drawable art = useBanner ? banner : icon;
        if (art == null) return out;
        int w = Math.max(1, art.getIntrinsicWidth()), h = Math.max(1, art.getIntrinsicHeight());
        Bitmap probe = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        art.setBounds(0, 0, 64, 64);
        art.draw(new Canvas(probe));
        int corner = probe.getPixel(3, 3);
        boolean opaque = Color.alpha(corner) > 240;
        if (w > h * 1.3f) {
            c.drawColor(opaque ? corner : 0xFF17171C);
            int hh = s * h / w;
            art.setBounds(0, (s - hh) / 2, s, (s + hh) / 2);
        } else if (opaque) {
            art.setBounds(0, 0, s, s);
        } else {
            c.drawColor(Color.WHITE);
            art.setBounds(22, 22, s - 22, s - 22);
        }
        art.draw(c);
        return out;
    }

    /** A thick glass pane: the wallpaper shows through its edge, light falls from the top left. */
    private Bitmap liquidGlass(Bitmap art) {
        int s = 192;
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        RectF all = new RectF(0, 0, s, s), inner = new RectF(13, 13, s - 13, s - 13);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setShader(new LinearGradient(0, 0, s, s, new int[]{0x66FFFFFF, 0x1AFFFFFF, 0x40A3E635},
                null, Shader.TileMode.CLAMP));
        c.drawRoundRect(all, 48, 48, p);

        p.setShader(null);
        p.setAlpha(235);
        Path clip = new Path();
        clip.addRoundRect(inner, 36, 36, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        c.drawBitmap(art, null, inner, p);
        c.restore();
        p.setAlpha(255);

        // Curved reflection across the upper half.
        Path pane = new Path();
        pane.addRoundRect(all, 48, 48, Path.Direction.CW);
        c.save();
        c.clipPath(pane);
        p.setShader(new LinearGradient(0, 0, 0, s * 0.5f, 0x70FFFFFF, 0x08FFFFFF, Shader.TileMode.CLAMP));
        c.drawOval(new RectF(-s * 0.3f, -s * 0.55f, s * 1.3f, s * 0.46f), p);
        c.restore();

        // Bright rim on the lit edge, a lime glint on the opposite one.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3.5f);
        p.setShader(new LinearGradient(0, 0, s, s, new int[]{0xF2FFFFFF, 0x26FFFFFF, 0x26FFFFFF, 0xE6A3E635},
                new float[]{0f, 0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(2, 2, s - 2, s - 2), 46, 46, p);
        return out;
    }

    /** Soft lime light behind the selected icon, fading out to nothing. */
    private static final class Glow extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float centerY, radius;

        Glow(float centerY, float radius) {
            this.centerY = centerY;
            this.radius = radius;
        }

        @Override public void draw(Canvas c) {
            float x = getBounds().exactCenterX();
            p.setShader(new RadialGradient(x, centerY, radius, new int[]{0xFFA3E635, 0xA6A3E635, 0x00A3E635},
                    new float[]{0.6f, 0.76f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(x, centerY, radius, p);
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // ------------------------------------------------------------ dock

    /** Bottom menu: glass pill, icon over label, lit pill for the current item. */
    private void addDock(int glyph, String name, View.OnClickListener click) {
        final int idle = 0xFFD4D4D8;
        LinearLayout v = new LinearLayout(this);
        v.setId(View.generateViewId());
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER);
        v.setFocusable(true);
        v.setClickable(true);
        v.setOnClickListener(click);

        Glyph icon = new Glyph(glyph);
        icon.tint(idle);
        ImageView image = new ImageView(this);
        image.setImageDrawable(icon);
        v.addView(image, new LinearLayout.LayoutParams(dp(20), dp(20)));
        TextView label = text(11, Typeface.create("sans-serif-medium", Typeface.NORMAL), idle);
        label.setText(name);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(3);
        v.addView(label, lp);

        v.setTag(new Object[]{icon, label});
        v.setOnFocusChangeListener((view, has) -> paintDock());
        dock.addView(v, new LinearLayout.LayoutParams(dp(96), dp(48)));
        dockItems.add(v);
    }

    /** Start stays lit while we are on the home screen, like the current tab in a tab bar. */
    private void paintDock() {
        boolean elsewhere = false;
        for (int i = 1; i < dockItems.size(); i++) elsewhere |= dockItems.get(i).isFocused();
        for (int i = 0; i < dockItems.size(); i++) {
            View v = dockItems.get(i);
            boolean lit = v.isFocused() || (i == 0 && !elsewhere);
            int color = lit ? LIME : 0xFFD4D4D8;
            Object[] parts = (Object[]) v.getTag();
            v.setBackground(lit ? new Pill(true, getResources().getDisplayMetrics().density) : null);
            ((Glyph) parts[0]).tint(color);
            ((TextView) parts[1]).setTextColor(color);
            // The remote cursor lifts its item, so it differs from the merely lit Start.
            v.animate().scaleX(v.isFocused() ? 1.1f : 1f).scaleY(v.isFocused() ? 1.1f : 1f).setDuration(150).start();
        }
    }

    /** Glass capsule with a bright top edge; the active one also glows lime from below. */
    private static final class Pill extends Drawable {
        private final boolean active;
        private final float density;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Pill(boolean active, float density) {
            this.active = active;
            this.density = density;
        }

        @Override public void draw(Canvas c) {
            RectF r = new RectF(getBounds());
            float round = r.height() / 2f;
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor(active ? 0x33A3E635 : 0xA6141816); // smoked base stands in for the blur
            c.drawRoundRect(r, round, round, p);
            p.setColor(0xFFFFFFFF);
            p.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                    active ? new int[]{0x2BFFFFFF, 0x0DFFFFFF, 0x0DFFFFFF} : new int[]{0x1CFFFFFF, 0x09FFFFFF, 0x0FFFFFFF},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, round, round, p);
            if (active) {
                p.setShader(new LinearGradient(0, r.top, 0, r.bottom, new int[]{0x00A3E635, 0x00A3E635, 0x59A3E635},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                c.drawRoundRect(r, round, round, p);
            }
            float w = density;
            r.inset(w / 2, w / 2);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w);
            p.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                    new int[]{active ? 0x80FFFFFF : 0x55FFFFFF, 0x1FFFFFFF, 0x21FFFFFF},
                    new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, round, round, p);
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Line icons drawn on a 24x24 grid. */
    private static final class Glyph extends Drawable {
        private final int kind;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Glyph(int kind) {
            this.kind = kind;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(Color.WHITE);
        }

        void tint(int color) {
            p.setColor(color);
            invalidateSelf();
        }

        @Override public void draw(Canvas c) {
            c.save();
            c.translate(getBounds().left, getBounds().top);
            c.scale(getBounds().width() / 24f, getBounds().height() / 24f);
            Path q = new Path();
            if (kind == 0) {
                q.moveTo(10, 4); q.lineTo(20, 4); q.lineTo(20, 20); q.lineTo(10, 20);
                q.moveTo(3, 12); q.lineTo(14, 12);
                q.moveTo(10, 8); q.lineTo(14, 12); q.lineTo(10, 16);
            } else if (kind == 1) {
                q.addArc(new RectF(-1, 5, 25, 31), 228, 84);
                q.addArc(new RectF(4, 10, 20, 26), 230, 80);
                q.addArc(new RectF(8.5f, 14.5f, 15.5f, 21.5f), 232, 76);
                q.moveTo(12, 19.5f); q.lineTo(12.1f, 19.5f);
            } else if (kind == 2) {
                q.addCircle(12, 12, 3, Path.Direction.CW);
                q.addCircle(12, 12, 7, Path.Direction.CW);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4;
                    q.moveTo(12 + 7 * (float) Math.cos(a), 12 + 7 * (float) Math.sin(a));
                    q.lineTo(12 + 10 * (float) Math.cos(a), 12 + 10 * (float) Math.sin(a));
                }
            } else if (kind == 5) {
                q.moveTo(3, 11); q.lineTo(12, 3.5f); q.lineTo(21, 11);
                q.moveTo(5, 10); q.lineTo(5, 20); q.lineTo(19, 20); q.lineTo(19, 10);
                q.moveTo(10, 20); q.lineTo(10, 14); q.lineTo(14, 14); q.lineTo(14, 20);
            } else if (kind == 3) {
                q.addRoundRect(new RectF(3, 4, 21, 20), 3, 3, Path.Direction.CW);
                q.moveTo(4, 17); q.lineTo(9, 12); q.lineTo(13, 16); q.lineTo(16, 13); q.lineTo(20, 17);
                q.addCircle(16, 9, 1.4f, Path.Direction.CW);
            } else {
                q.moveTo(6, 8); q.lineTo(18, 8); q.lineTo(19, 20); q.lineTo(5, 20); q.close();
                q.moveTo(9, 10); q.lineTo(9, 6);
                q.addArc(new RectF(9, 3, 15, 9), 180, 180);
                q.moveTo(15, 6); q.lineTo(15, 10);
            }
            c.drawPath(q, p);
            c.restore();
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }


    private void openStore() {
        Intent i = getPackageManager().getLeanbackLaunchIntentForPackage("com.android.vending");
        if (i != null) open(i);
    }

    private void open(Intent i) {
        try {
            startActivity(i);
        } catch (RuntimeException e) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------ wallpaper and clock

    private void nextWallpaper() {
        int next = (getPreferences(MODE_PRIVATE).getInt("wall", 0) + 1) % 3;
        getPreferences(MODE_PRIVATE).edit().putInt("wall", next).apply();
        showWallpaper();
    }

    private void showWallpaper() {
        loadWallpaper();
        // The second layer repeats the picture; drifting against the first, it makes the smoke flow.
        shimmer.setImageBitmap(((BitmapDrawable) background.getDrawable()).getBitmap());
        shimmer.setColorFilter(background.getColorFilter());
    }

    private void startFlow() {
        stopFlow();
        flow.add(drift(background, 14000, 1.06f, 1.18f, -dp(22), dp(22), dp(10), -dp(10), 1f, 1f));
        flow.add(drift(shimmer, 9000, 1.22f, 1.08f, dp(30), -dp(30), -dp(14), dp(14), 0f, 0.45f));
    }

    private void stopFlow() {
        for (Animator a : flow) a.cancel();
        flow.clear();
    }

    /** Endless there-and-back pan, zoom and fade; only the GPU does any work per frame. */
    private Animator drift(View v, long ms, float s0, float s1, float x0, float x1, float y0, float y1,
                           float a0, float a1) {
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.SCALE_X, s0, s1),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, s0, s1),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_X, x0, x1),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, y0, y1),
                PropertyValuesHolder.ofFloat(View.ALPHA, a0, a1));
        a.setDuration(ms);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.start();
        return a;
    }

    private void loadWallpaper() {
        int w = getPreferences(MODE_PRIVATE).getInt("wall", 0);
        if (w != 2) {
            try (InputStream in = getAssets().open(w == 0 ? "wall1.jpg" : "wall2.jpg")) {
                background.setImageBitmap(BitmapFactory.decodeStream(in));
                // Smoked scrim keeps white labels readable over the bright strands.
                background.setColorFilter(0x40000000, PorterDuff.Mode.SRC_ATOP);
                return;
            } catch (java.io.IOException ignored) { }
        }
        background.clearColorFilter();
        background.setImageBitmap(gradient(INK, 0xFF2A3D0C, 0xFF101014, 0xFF0D1A08, 0xFF3F6212));
    }

    /** Base colour plus four soft light pools, one per corner; drawn small and stretched. */
    private Bitmap gradient(int base, int topLeft, int topRight, int bottomLeft, int bottomRight) {
        Bitmap bm = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        c.drawColor(base);
        float[][] at = {{80, 20}, {940, 30}, {230, 500}, {890, 520}};
        int[] col = {topLeft, topRight, bottomLeft, bottomRight};
        float[] radius = {600, 650, 650, 600};
        Paint p = new Paint(Paint.DITHER_FLAG);
        for (int i = 0; i < 4; i++) {
            p.setShader(new RadialGradient(at[i][0], at[i][1], radius[i] * 0.85f,
                    col[i], col[i] & 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, 960, 540, p);
        }
        return bm;
    }

    private void updateClock() {
        Locale loc = Locale.getDefault();
        Date now = new Date();
        timeView.setText(new SimpleDateFormat("HH:mm", loc).format(now));
        dateView.setText(new SimpleDateFormat("EEEE  \u00b7  d MMMM", loc).format(now));
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String hello = getString(h < 5 ? R.string.night : h < 12 ? R.string.morning : h < 18 ? R.string.day : R.string.evening);
        String owner = getString(R.string.owner_name).trim();
        helloView.setText(owner.isEmpty() ? hello + "." : hello + ", " + owner + ".");
    }

    // ------------------------------------------------------------ helpers

    /** Translucent fill with a rim lit from the top left. */
    private Drawable glass(int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0x40FFFFFF, 0x14FFFFFF, 0x26A3E635});
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(dp(1), 0x80A3E635);
        return g;
    }

    private android.view.ViewOutlineProvider rounded(int radiusDp) {
        return new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(radiusDp));
            }
        };
    }

    private TextView text(int sp, Typeface face, int color) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTypeface(face);
        t.setTextColor(color);
        return t;
    }

    private void put(View v, int w, int h, int gravity, int l, int t, int r, int b) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w, h, gravity);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        root.addView(v, p);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
