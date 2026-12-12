package com.rays.vortex;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    static final int VOID = 0xFF0B0710, PLUM = 0xFF2A1633, PINK = 0xFFE89BEA, HOT = 0xFFFF4FD8, WHITE = 0xFFF4EEF7;
    String pkg, name;
    Drawable icon;
    Stage stage;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 28)
            getWindow().getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        stage = new Stage(this);
        stage.cine = b == null ? 0 : -1;
        setContentView(stage);
        select(getPreferences(0).getString("pkg", null));
    }
    @Override protected void onResume() { super.onResume(); stage.launchAt = 0; stage.introAt = SystemClock.uptimeMillis(); stage.pool.autoResume(); }
    @Override protected void onPause() { super.onPause(); stage.pool.autoPause(); }
    @Override protected void onDestroy() { stage.pool.release(); super.onDestroy(); }
    @Override public void onBackPressed() { if (stage.menu.to == 1) stage.menu.to = 0; else super.onBackPressed(); }
    @Override public void onWindowFocusChanged(boolean f) { if (f) immerse(getWindow()); }
    static void immerse(Window w) { w.getDecorView().setSystemUiVisibility(5894); }

    void select(String p) {
        pkg = null; name = null; icon = null;
        if (p != null) try {
            PackageManager pm = getPackageManager();
            ApplicationInfo a = pm.getApplicationInfo(p, 0);
            icon = a.loadIcon(pm).mutate();
            name = a.loadLabel(pm).toString();
            pkg = p;
        } catch (PackageManager.NameNotFoundException ignored) { }
        getPreferences(0).edit().putString("pkg", pkg).apply();
    }

    List<ResolveInfo> apps(boolean all) {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> out = new ArrayList<>();
        for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            ApplicationInfo a = r.activityInfo.applicationInfo;
            boolean game = a.category == ApplicationInfo.CATEGORY_GAME || (a.flags & ApplicationInfo.FLAG_IS_GAME) != 0;
            if ((all || game) && !a.packageName.equals(getPackageName())) out.add(r);
        }
        out.sort(new ResolveInfo.DisplayNameComparator(pm));
        return out;
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(8), dp(8), dp(8));
        return t;
    }
    GradientDrawable box() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x22FFFFFF); g.setStroke(1, 0x44FFFFFF); g.setCornerRadius(dp(18));
        return g;
    }

    void picker() {
        Dialog d = new Dialog(this, android.R.style.Theme_Material_NoActionBar_Fullscreen);
        final List<ResolveInfo> list = new ArrayList<>(apps(false));
        final boolean[] all = { list.isEmpty() };
        if (all[0]) list.addAll(apps(true));
        PackageManager pm = getPackageManager();
        BaseAdapter ad = new BaseAdapter() {
            public int getCount() { return list.size(); }
            public Object getItem(int i) { return list.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup parent) {
                LinearLayout c = new LinearLayout(MainActivity.this);
                c.setOrientation(LinearLayout.VERTICAL); c.setGravity(Gravity.CENTER);
                c.setPadding(dp(6), dp(12), dp(6), dp(6)); c.setBackground(box());
                ImageView im = new ImageView(MainActivity.this);
                im.setImageDrawable(list.get(i).loadIcon(pm));
                c.addView(im, dp(52), dp(52));
                TextView t = text(list.get(i).loadLabel(pm).toString(), 13, WHITE);
                t.setSingleLine();
                c.addView(t);
                return c;
            }
        };
        LinearLayout root = new LinearLayout(this), head = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(40), dp(12), dp(40), dp(8));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] { VOID, PLUM }));
        TextView title = text("Choose your game", 22, WHITE);
        title.setGravity(Gravity.START);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView toggle = text(all[0] ? "Showing all apps" : "Show all apps", 14, PINK);
        toggle.setBackground(box());
        toggle.setOnClickListener(v -> {
            all[0] = !all[0];
            list.clear(); list.addAll(apps(all[0])); ad.notifyDataSetChanged();
            toggle.setText(all[0] ? "Show games only" : "Show all apps");
        });
        head.addView(toggle);
        root.addView(head);
        GridView grid = new GridView(this);
        grid.setNumColumns(6);
        grid.setHorizontalSpacing(dp(10)); grid.setVerticalSpacing(dp(10));
        grid.setPadding(0, dp(12), 0, 0);
        grid.setAdapter(ad);
        grid.setOnItemClickListener((p, v, i, id) -> { select(list.get(i).activityInfo.packageName); d.dismiss(); });
        root.addView(grid, -1, -1);
        d.setContentView(root);
        d.show();
        immerse(d.getWindow());
    }

    void optimize() {
        ActivityManager am = getSystemService(ActivityManager.class);
        for (ResolveInfo r : apps(true))
            if (!r.activityInfo.packageName.equals(pkg)) am.killBackgroundProcesses(r.activityInfo.packageName);
    }
    String freeRam() {
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        getSystemService(ActivityManager.class).getMemoryInfo(m);
        return String.format(Locale.US, "%.1f GB RAM free", m.availMem / 1073741824f);
    }

    void launch() {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) startActivity(i);
        else { Toast.makeText(this, "That game can't be opened. Pick another.", 0).show(); select(null); stage.launchAt = 0; }
    }

    static class Spring {
        float x, v, to;
        Spring(float x, float to) { this.x = x; this.to = to; }
        void step(float dt) { v += ((to - x) * 260 - v * 17) * dt; x += v * dt; }
    }

    class Stage extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Path path = new Path();
        final RectF card = new RectF(), boost = new RectF(), r = new RectF();
        final Spring enter = new Spring(0, 1), press = new Spring(1, 1), push = new Spring(1, 1), tx = new Spring(0, 0), ty = new Spring(0, 0);
        final android.graphics.Camera cam = new android.graphics.Camera();
        final Matrix mx = new Matrix();
        long introAt, launchAt, last, ramAt;
        String ram = "", baked;
        Bitmap art;
        int held;
        float w, h, u;
        final Spring menu = new Spring(0, 0);
        final RectF menuBtn = new RectF(), soundRow = new RectF(), replayRow = new RectF();
        final SoundPool pool;
        final Bitmap logo;
        int sTap, sBoost, sIntro;
        final long born = SystemClock.uptimeMillis();
        long cine = -1;
        int stream;
        boolean sound;
        Bitmap tile;
        Stage(Context c) {
            super(c);
            logo = BitmapFactory.decodeResource(getResources(), R.drawable.rr_logo);
            sound = getPreferences(0).getBoolean("sound", true);
            pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).build()).build();
            pool.setOnLoadCompleteListener((sp, id, status) -> { if (id == sIntro && cine == 0) startCine(); });
            sIntro = pool.load(c, R.raw.intro, 1);
            sTap = pool.load(c, R.raw.tap, 1);
            sBoost = pool.load(c, R.raw.boost, 1);
        }
        void play(int id) { if (sound) stream = pool.play(id, 1, 1, 1, 0, 1); }
        void startCine() { cine = SystemClock.uptimeMillis(); play(sIntro); }

        void grad(float x0, float y0, float x1, float y1, int a, int b) {
            p.setStyle(Paint.Style.FILL); p.setColor(-1);
            p.setShader(new LinearGradient(x0, y0, x1, y1, a, b, Shader.TileMode.CLAMP));
        }
        void solid(int color) { p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(color); }
        void stroke(int color, float width) {
            solid(color); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width * u); p.setStrokeCap(Paint.Cap.ROUND);
        }
        void shadow(boolean on) { if (on) p.setShadowLayer(4 * u, 0, 2 * u, 0x99000000); else p.clearShadowLayer(); }
        void say(Canvas c, String s, float x, float y, float size, int color, Paint.Align al) {
            solid(color); p.setTextSize(size * u); p.setTextAlign(al);
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            c.drawText(s, x, y, p);
        }
        void shape(Canvas c, float corner, float... a) {
            path.reset(); path.moveTo(a[0] * u + w / 2, a[1] * u);
            for (int i = 2; i < a.length; i += 2) path.lineTo(a[i] * u + w / 2, a[i + 1] * u);
            path.close();
            p.setPathEffect(new CornerPathEffect(corner * u)); c.drawPath(path, p); p.setPathEffect(null);
        }
        void type(String family, float spacing) {
            p.setTypeface(Typeface.create(family, Typeface.BOLD)); p.setLetterSpacing(spacing);
        }
        void text(Canvas c, String s, float x, float y, float size, int color, Paint.Align al, float spacing) {
            solid(color); p.setTextSize(size * u); p.setTextAlign(al); type("sans-serif-condensed", spacing);
            c.drawText(s, x, y, p); p.setLetterSpacing(0);
        }
        Bitmap snap(int n) {
            Bitmap bm = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
            icon.setBounds(0, 0, n, n); icon.draw(new Canvas(bm));
            return bm;
        }
        void image(Canvas c, Bitmap bm, RectF to, float radius, int alpha) {
            BitmapShader sh = new BitmapShader(bm, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            float k = Math.max(to.width() / bm.getWidth(), to.height() / bm.getHeight());
            m.setScale(k, k); m.postTranslate(to.centerX() - bm.getWidth() * k / 2, to.centerY() - bm.getHeight() * k / 2);
            sh.setLocalMatrix(m);
            solid(-1); p.setShader(sh); p.setAlpha(alpha); c.drawRoundRect(to, radius, radius, p);
            p.setAlpha(255); p.setShader(null);
        }

        // Everything static on the card is drawn once, so each frame only moves one picture.
        void bake() {
            int pad = (int) (8 * u);
            art = Bitmap.createBitmap((int) card.width() + pad * 2, (int) card.height() + pad * 2, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(art);
            c.translate(pad - card.left, pad - card.top);
            float rad = 6 * u, t = card.top;
            solid(0xFF4A3456); shadow(true); c.drawRoundRect(card, rad, rad, p); shadow(false);
            if (icon != null) image(c, snap(768), card, rad, 140);
            grad(0, t, 0, card.bottom, 0x662E1838, 0xCC1E0F26); c.drawRoundRect(card, rad, rad, p);
            stroke(0x26FFFFFF, .2f); c.drawRoundRect(card, rad, rad, p);
            float size = 20 * u, gap = 6 * u, cy = card.centerY();
            String label = icon == null ? "No app" : name;
            p.setTextSize(7.5f * u); type("sans-serif-condensed", 0);
            int fit = p.breakText(label, true, card.width() - size - gap - 12 * u, null);
            if (fit < label.length()) label = label.substring(0, Math.max(1, fit - 1)) + "…";
            float wide = Math.max(p.measureText(label), 30 * u), x = (w - size - gap - wide) / 2;
            tile = icon == null ? null : snap((int) size);
            r.set(x, cy - size / 2, x + size, cy + size / 2);
            if (tile != null) image(c, tile, r, 5 * u, 255);
            else {
                solid(0x1FFFFFFF); c.drawRoundRect(r, 5 * u, 5 * u, p);
                stroke(PINK, .6f);
                c.drawLine(r.centerX() - 4 * u, cy, r.centerX() + 4 * u, cy, p);
                c.drawLine(r.centerX(), cy - 4 * u, r.centerX(), cy + 4 * u, p);
            }
            x = r.right + gap;
            text(c, label, x, cy + u, 7.5f, WHITE, Paint.Align.LEFT, 0);
            text(c, icon == null ? "Tap to choose a game" : "Tap to change", x, cy + 8 * u, 3.4f, 0xCCF4EEF7, Paint.Align.LEFT, .03f);
        }

        void backdrop(Canvas c, long now) {
            grad(0, 0, w * .4f, h, 0xFF2B1731, 0xFF09060D); c.drawRect(0, 0, w, h, p);
            for (int side = -1; side <= 1; side += 2) {
                c.save(); c.scale(side, 1, w / 2, 0);
                for (int i = 0; i < 4; i++) {
                    float x0 = i * 13 * u, y1 = (30 + i * 17) * u, x1 = w * .5f - (i * 9) * u;
                    stroke(i % 2 == 0 ? 0x40FFFFFF : 0x22FFFFFF, i % 2 == 0 ? .25f : .15f);
                    c.drawLine(x0, 0, x1, y1, p);
                    c.drawLine(0, (14 + i * 15) * u, x1 * .7f, 0, p);
                    float q = ((now + i * 900 + (side > 0 ? 450 : 0)) % 3600) / 3600f;
                    stroke(0xCCFFFFFF, .4f);
                    c.drawLine(x0 + (x1 - x0) * q, y1 * q, x0 + (x1 - x0) * Math.min(1, q + .05f), y1 * Math.min(1, q + .05f), p);
                }
                c.restore();
            }
        }

        @Override protected void onDraw(Canvas c) {
            w = getWidth(); h = getHeight(); u = h / 100;
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(.032f, (now - last) / 1000f); last = now;
            if (now - introAt < 100) { enter.x = 0; enter.v = 0; }
            for (Spring s : new Spring[] { enter, press, push, tx, ty, menu }) s.step(dt);
            if (now - ramAt > 1000) { ramAt = now; ram = freeRam(); }
            float away = 1 - enter.x;
            if (launchAt > 0 || (cine == 0) || (cine > 0 && now - cine < 3200)) {
                if (launchAt > 0) drawBoost(c, now);
                else drawCine(c, now);
                postInvalidateOnAnimation();
                return;
            }
            backdrop(c, now);

            // header notch with a turning vortex mark
            c.save(); c.translate(0, -14 * u * away);
            solid(0xF2241329); shape(c, 3, -20, -5, 20, -5, 13, 12, -13, 12);
            stroke(PINK, .65f);
            for (int i = 0; i < 3; i++) {
                float k = (1 + i) * 1.15f * u;
                r.set(w / 2 - k, 5.5f * u - k, w / 2 + k, 5.5f * u + k);
                c.drawArc(r, now / 9f + i * 120, 200, false, p);
            }
            c.restore();

            // card
            float cw = Math.min(w * .56f, 122 * u), l = (w - cw) / 2, cy = 47 * u;
            card.set(l, 23 * u, l + cw, 71 * u);
            String key = pkg + "|" + getWidth() + "x" + getHeight();
            if (!key.equals(baked)) { bake(); baked = key; }
            cam.save(); cam.rotateX(ty.x); cam.rotateY(tx.x); cam.getMatrix(mx); cam.restore();
            mx.preTranslate(-w / 2, -cy); mx.postTranslate(w / 2, cy + 90 * u * away);
            c.save(); c.concat(mx); c.scale(press.x, press.x, w / 2, cy);
            solid(-1); c.drawBitmap(art, l - (int) (8 * u), card.top - (int) (8 * u), p);
            c.restore();

            // boost dock, mirrors the header
            c.save(); c.translate(0, 24 * u * away);
            stroke(0x55F3C4F4, .25f);
            c.drawLine(0, 93 * u, w / 2 - 31 * u, 93 * u, p); c.drawLine(w / 2 + 31 * u, 93 * u, w, 93 * u, p);
            solid(0xFF2A1633); shape(c, 3, -34, 106, -25, 82, 25, 82, 34, 106);
            c.scale(push.x, push.x, w / 2, 100 * u);
            grad(0, 82 * u, 0, h, pkg != null ? 0xFFDD93E1 : 0xFF6B4A73, pkg != null ? 0xFFC66BCD : 0xFF48304F);
            shape(c, 2.5f, -29, 106, -22, 85, 22, 85, 29, 106);
            text(c, "BOOST", w / 2, 94 * u, 5, pkg != null ? VOID : 0xAAF4EEF7, Paint.Align.CENTER, .3f);
            boost.set(w / 2 - 33 * u, 81 * u, w / 2 + 33 * u, h);
            c.restore();

            // menu button
            menuBtn.set(w - 17 * u, 4 * u, w - 5 * u, 16 * u);
            solid(0xF2352040); c.drawRoundRect(menuBtn, 3.5f * u, 3.5f * u, p);
            stroke(PINK, .7f);
            for (int n = 0; n < 3; n++) {
                float y = (7.3f + n * 2.7f) * u;
                c.drawLine(w - 14 * u, y, w - (n == 2 ? 10 : 8) * u, y, p);
            }
            if (menu.x > .01f) drawMenu(c);
            if (launchAt > 0) drawBoost(c, now);
            if (cine >= 0) drawCine(c, now);
            postInvalidateOnAnimation();
        }

        void drawMenu(Canvas c) {
            solid((int) (170 * Math.min(1, menu.x)) << 24); c.drawRect(0, 0, w, h, p);
            float l = w - 100 * u * menu.x, x = l + 8 * u;
            r.set(l, -8 * u, l + 112 * u, h + 8 * u);
            solid(0xFF1E1025); c.drawRoundRect(r, 7 * u, 7 * u, p);
            text(c, "Menu", x, 14 * u, 8, WHITE, Paint.Align.LEFT, 0);
            r.set(x, 22 * u, x + 14 * u, 22 * u + 14 * u * logo.getHeight() / logo.getWidth());
            solid(-1); c.drawBitmap(logo, null, r, p);
            text(c, "Vortex Booster", x + 19 * u, 28 * u, 5, WHITE, Paint.Align.LEFT, 0);
            text(c, "Owned by Rays Render", x + 19 * u, 34.5f * u, 3.8f, PINK, Paint.Align.LEFT, 0);
            text(c, "A free game launcher and booster. No paywall.", x, 45 * u, 3.5f, 0xAAF4EEF7, Paint.Align.LEFT, 0);
            row(c, new RectF(), 51, "FPS counter", "Coming soon");
            row(c, soundRow, 66, "Sound effects", sound ? "On" : "Off");
            row(c, replayRow, 81, "Intro", "Replay");
        }
        void row(Canvas c, RectF box, float top, String label, String value) {
            float l = w - 100 * u * menu.x;
            box.set(l + 6 * u, top * u, l + 94 * u, (top + 12) * u);
            solid(0x18FFFFFF); c.drawRoundRect(box, 3.5f * u, 3.5f * u, p);
            text(c, label, box.left + 5 * u, (top + 7.6f) * u, 4.4f, WHITE, Paint.Align.LEFT, 0);
            text(c, value, box.right - 5 * u, (top + 7.6f) * u, 4, PINK, Paint.Align.RIGHT, 0);
        }

        void drawBoost(Canvas c, long now) {
            float q = Math.min(1, (now - launchAt) / 3400f), e = q * q * (3 - 2 * q), cx = w / 2;
            solid(0xFF0D0811); c.drawRect(0, 0, w, h, p);
            stroke(PINK, 1);
            for (int n = 0; n < 3; n++) {
                float k = (17 + n * 4) * u;
                r.set(cx - k, 35 * u - k, cx + k, 35 * u + k);
                c.drawArc(r, (n % 2 == 0 ? 1 : -1) * (now - launchAt) * (.12f + n * .04f) + n * 100, 70 + 200 * e, false, p);
            }
            r.set(cx - 11 * u, 24 * u, cx + 11 * u, 46 * u);
            if (tile != null) image(c, tile, r, 5 * u, 255);
            text(c, (int) (e * 100) + "%", cx, 72 * u, 10, WHITE, Paint.Align.CENTER, 0);
            for (int n = 0; n < 24; n++) {
                float x = cx + (n - 12) * 4 * u;
                solid(n < e * 24 ? 0xFFE3A6E8 : 0x22FFFFFF);
                shape(c, .3f, (x + u - cx) / u, 78, (x + 3.8f * u - cx) / u, 78, (x + 2.8f * u - cx) / u, 84, (x - cx) / u, 84);
            }
            String step = q < .35f ? "Warming up" : q < .7f ? "Asking background apps to close" : "Launching " + name;
            text(c, step, cx, 93 * u, 4.5f, PINK, Paint.Align.CENTER, .05f);
            if (q >= 1 && launchAt != Long.MAX_VALUE) { launchAt = Long.MAX_VALUE; post(MainActivity.this::launch); }
        }

        float ease(float t, float from, float length) {
            float k = Math.max(0, Math.min(1, (t - from) / length));
            return 1 - (1 - k) * (1 - k) * (1 - k);
        }
        void poster(Canvas c, float t) {
            float cx = w / 2, cy = 40 * u;
            solid(0xFF0B0710); c.drawRect(0, 0, w, h, p);
            float in = 1 - ease(t, 0, .7f), shift = in * w / u;
            float side = w / u / 2;
            solid(PLUM); shape(c, .1f, side - 62 + shift, 0, side + shift, 0, side + shift, 40, side - 22 + shift, 40);
            solid(0xFFC66BCD); shape(c, .1f, -side - shift, 62, -side + 52 - shift, 100, -side - shift, 100);
            c.save();
            if (t > 1.1f && t < 1.5f) c.translate((float) Math.sin(t * 90) * 5 * u * (1.5f - t), 0);
            float k = Math.max(0, Math.min(1, (t - .35f) / .75f));
            float scale = t < 1.1f ? 1 + 5 * (1 - k * k * k) : 1 - .14f * (float) (Math.sin((t - 1.1f) * 17) * Math.exp(-(t - 1.1f) * 7));
            if (t > .35f) {
                c.scale(scale, scale, cx, cy);
                r.set(cx - 22 * u, cy - 22 * u, cx + 22 * u, cy + 22 * u);
                r.offset(2.5f * u, 2.5f * u); solid(PINK); c.drawRect(r, p);
                r.offset(-2.5f * u, -2.5f * u); solid(0xFF0B0710); c.drawRect(r, p);
                stroke(WHITE, 1); c.drawRect(r, p);
                float lw = 30 * u, lh = lw * logo.getHeight() / logo.getWidth();
                RectF to = new RectF(cx - lw / 2, cy - lh / 2, cx + lw / 2, cy + lh / 2);
                boolean glitch = t > 1.1f && t < 1.55f;
                for (int n = 0; n < 6; n++) {
                    c.save();
                    c.clipRect(0, to.top + lh * n / 6, w, to.top + lh * (n + 1) / 6);
                    if (glitch) c.translate((float) Math.sin(t * 70 + n * 2.4f) * 6 * u * (1.55f - t), 0);
                    solid(-1); c.drawBitmap(logo, null, to, p);
                    c.restore();
                }
            }
            c.restore();
            float wipe = ease(t, 1.7f, .6f);
            if (wipe > 0) {
                c.save(); c.clipRect(cx - 42 * u, 0, cx - 42 * u + 84 * u * wipe, h);
                solid(PINK); c.drawRect(cx - 42 * u, 70 * u, cx + 42 * u, 84 * u, p);
                text(c, "RAYS RENDER", cx, 80.5f * u, 9, VOID, Paint.Align.CENTER, .2f);
                c.restore();
            }
            if (t > 2.3f) text(c, "presents Vortex Booster", cx, 93 * u, 4, WHITE, Paint.Align.CENTER, .15f);
        }
        void drawCine(Canvas c, long now) {
            if (cine == 0) {
                solid(0xFF0B0710); c.drawRect(0, 0, w, h, p);
                if (now - born > 1500) startCine();
                return;
            }
            float t = (now - cine) / 1000f;
            if (t < 3.2f) { introAt = now; poster(c, t); return; }
            float open = ease(t, 3.2f, .8f);
            if (open >= 1) { cine = -1; return; }
            for (int half = 0; half < 2; half++) {
                c.save(); c.translate(0, (half == 0 ? -1 : 1) * open * h / 2);
                c.clipRect(0, half * h / 2, w, (half + 1) * h / 2);
                poster(c, 3.2f);
                solid(PINK); c.drawRect(0, h / 2 - (half == 0 ? u : 0), w, h / 2 + (half == 0 ? 0 : u), p);
                c.restore();
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            int action = e.getAction();
            boolean up = action == MotionEvent.ACTION_UP;
            if (cine >= 0) {
                if (up && cine > 0) { pool.stop(stream); cine = -1; introAt = SystemClock.uptimeMillis(); }
                return true;
            }
            if (launchAt != 0) return true;
            if (menu.to == 1) {
                if (up) {
                    if (soundRow.contains(x, y)) { sound = !sound; getPreferences(0).edit().putBoolean("sound", sound).apply(); play(sTap); }
                    else if (replayRow.contains(x, y)) { menu.to = 0; menu.x = 0; startCine(); }
                    else if (x < w - 100 * u) { menu.to = 0; play(sTap); }
                }
                return true;
            }
            int at = menuBtn.contains(x, y) ? 3 : card.contains(x, y) ? 1 : boost.contains(x, y) ? 2 : 0;
            if (action == MotionEvent.ACTION_DOWN) {
                held = at;
                if (at != 0) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            }
            boolean down = action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE;
            press.to = down && held == 1 ? .97f : 1;
            push.to = down && held == 2 ? .93f : 1;
            tx.to = down ? (x / w - .5f) * 14 : 0;
            ty.to = down ? (.5f - y / h) * 10 : 0;
            if (up && at == held && at != 0) {
                if (at == 3) { play(sTap); menu.to = 1; }
                else if (at == 1 || pkg == null) { play(sTap); picker(); }
                else {
                    play(sBoost);
                    launchAt = SystemClock.uptimeMillis();
                    new Thread(MainActivity.this::optimize).start();
                }
            }
            return true;
        }
    }
}
