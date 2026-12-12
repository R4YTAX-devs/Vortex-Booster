package com.rays.vortex;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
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
        setContentView(stage);
        select(getPreferences(0).getString("pkg", null));
    }
    @Override protected void onResume() { super.onResume(); restoreFocus(); stage.focused = focusOn(); stage.launchAt = 0; stage.introAt = SystemClock.uptimeMillis(); }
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

    NotificationManager nm() { return getSystemService(NotificationManager.class); }
    boolean focusOn() { return getPreferences(0).getBoolean("focus", false) && nm().isNotificationPolicyAccessGranted(); }
    void toggleFocus() {
        if (!nm().isNotificationPolicyAccessGranted()) {
            getPreferences(0).edit().putBoolean("focus", true).apply();
            Toast.makeText(this, "Allow Vortex Booster, then come back", 1).show();
            startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        } else getPreferences(0).edit().putBoolean("focus", !focusOn()).apply();
        stage.focused = focusOn();
    }
    void restoreFocus() {
        int old = getPreferences(0).getInt("oldFilter", 0);
        if (old != 0 && nm().isNotificationPolicyAccessGranted()) nm().setInterruptionFilter(old);
        getPreferences(0).edit().remove("oldFilter").apply();
    }
    void optimize() {
        if (focusOn()) {
            getPreferences(0).edit().putInt("oldFilter", nm().getCurrentInterruptionFilter()).apply();
            nm().setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
        }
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
        final RectF card = new RectF(), boost = new RectF(), toggle = new RectF(), r = new RectF();
        final Spring enter = new Spring(0, 1), press = new Spring(1, 1), push = new Spring(1, 1), tx = new Spring(0, 0), ty = new Spring(0, 0), knob = new Spring(0, 0);
        final android.graphics.Camera cam = new android.graphics.Camera();
        final Matrix mx = new Matrix();
        long introAt, launchAt, last, ramAt;
        String ram = "", baked;
        Bitmap art;
        boolean focused;
        int held;
        float w, h, u;
        Stage(Context c) { super(c); }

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
            float rad = 5 * u, l = card.left, t = card.top, rt = card.right, b = card.bottom;
            solid(0xFF24152B); shadow(true); c.drawRoundRect(card, rad, rad, p); shadow(false);
            if (icon != null) image(c, Bitmap.createScaledBitmap(snap(12), 96, 96, true), card, rad, 150);
            grad(l, t, rt, b, 0x66150B1A, 0xEE150B1A); c.drawRoundRect(card, rad, rad, p);
            grad(0, t, 0, t + 22 * u, 0x2BFFFFFF, 0x00FFFFFF); c.drawRoundRect(card, rad, rad, p);
            solid(0x55000000); c.drawRoundRect(new RectF(l, b - 14 * u, rt, b), rad, rad, p);
            stroke(0x22FFFFFF, .2f); c.drawLine(l, b - 14 * u, rt, b - 14 * u, p);
            grad(l, t, rt, b, 0x99F3C4F4, 0x22F3C4F4); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(.3f * u);
            c.drawRoundRect(card, rad, rad, p);
            r.set(l + 6 * u, t + 6 * u, l + 34 * u, t + 34 * u);
            solid(0xFF1A0E20); shadow(true); c.drawRoundRect(r, 4 * u, 4 * u, p); shadow(false);
            if (icon != null) image(c, snap((int) r.width()), r, 4 * u, 255);
            else {
                stroke(PINK, .7f);
                c.drawLine(r.centerX() - 5 * u, r.centerY(), r.centerX() + 5 * u, r.centerY(), p);
                c.drawLine(r.centerX(), r.centerY() - 5 * u, r.centerX(), r.centerY() + 5 * u, p);
            }
            float x = r.right + 7 * u;
            String label = icon == null ? "No app" : name;
            p.setTextSize(8.5f * u); type("sans-serif-condensed", 0);
            int fit = p.breakText(label, true, rt - x - 5 * u, null);
            if (fit < label.length()) label = label.substring(0, Math.max(1, fit - 1)) + "…";
            text(c, label, x, t + 19 * u, 8.5f, WHITE, Paint.Align.LEFT, 0);
            text(c, icon == null ? "Tap to choose a game" : "Tap to change game", x, t + 27 * u, 3.8f, PINK, Paint.Align.LEFT, .03f);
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
            knob.to = focused ? 1 : 0;
            for (Spring s : new Spring[] { enter, press, push, tx, ty, knob }) s.step(dt);
            if (now - ramAt > 1000) { ramAt = now; ram = freeRam(); }
            float away = 1 - enter.x;
            backdrop(c, now);

            // header notch with a turning vortex mark
            c.save(); c.translate(0, -14 * u * away);
            solid(0xF21E1025); shape(c, 3, -46, -5, 46, -5, 35, 12, -35, 12);
            stroke(0x66F3C4F4, .25f); shape(c, 3, -46, -5, 46, -5, 35, 12, -35, 12);
            p.setTextSize(4 * u); type("sans-serif-condensed", .22f);
            float tw = p.measureText("VORTEX BOOSTER"), start = (w - tw - 9 * u) / 2;
            stroke(PINK, .65f);
            for (int i = 0; i < 3; i++) {
                float k = (1 + i) * 1.05f * u;
                r.set(start + 3 * u - k, 6 * u - k, start + 3 * u + k, 6 * u + k);
                c.drawArc(r, now / 9f + i * 120, 200, false, p);
            }
            text(c, "VORTEX BOOSTER", start + 9 * u, 7.4f * u, 4, WHITE, Paint.Align.LEFT, .22f);
            c.restore();

            // card
            float cw = Math.min(w * .6f, 132 * u), l = (w - cw) / 2, cy = 47 * u;
            card.set(l, 20 * u, l + cw, 74 * u);
            String key = pkg + "|" + getWidth() + "x" + getHeight();
            if (!key.equals(baked)) { bake(); baked = key; }
            cam.save(); cam.rotateX(ty.x); cam.rotateY(tx.x); cam.getMatrix(mx); cam.restore();
            mx.preTranslate(-w / 2, -cy); mx.postTranslate(w / 2, cy + 90 * u * away);
            c.save(); c.concat(mx); c.scale(press.x, press.x, w / 2, cy);
            solid(-1); c.drawBitmap(art, l - (int) (8 * u), card.top - (int) (8 * u), p);
            float row = card.bottom - 7 * u;
            text(c, "Focus mode", l + 6 * u, row + 1.4f * u, 4, WHITE, Paint.Align.LEFT, .03f);
            toggle.set(l + 31 * u, row - 3.5f * u, l + 45 * u, row + 3.5f * u);
            solid(focused ? 0xFFD884DE : 0x44FFFFFF); c.drawRoundRect(toggle, 4 * u, 4 * u, p);
            solid(-1); c.drawCircle(toggle.left + (3.5f + 7 * knob.x) * u, row, 2.7f * u, p);
            text(c, ram, card.right - 6 * u, row + 1.4f * u, 4, 0xCCF4EEF7, Paint.Align.RIGHT, .03f);
            c.restore();

            // boost dock, mirrors the header
            c.save(); c.translate(0, 24 * u * away);
            stroke(0x55F3C4F4, .25f);
            c.drawLine(0, 93 * u, w / 2 - 47 * u, 93 * u, p); c.drawLine(w / 2 + 47 * u, 93 * u, w, 93 * u, p);
            solid(0xFF2A1633); shape(c, 3, -50, 106, -36, 79, 36, 79, 50, 106);
            c.scale(push.x, push.x, w / 2, 100 * u);
            grad(0, 82 * u, 0, h, pkg != null ? 0xFFF6CDF7 : 0xFF6B4A73, pkg != null ? 0xFFC66BCD : 0xFF48304F);
            shape(c, 2.5f, -43, 106, -31.5f, 82.5f, 31.5f, 82.5f, 43, 106);
            text(c, "BOOST", w / 2, 93.5f * u, 7, pkg != null ? VOID : 0xAAF4EEF7, Paint.Align.CENTER, .3f);
            boost.set(w / 2 - 45 * u, 79 * u, w / 2 + 45 * u, h);
            c.restore();

            if (launchAt > 0) {
                float q = Math.min(1, (now - launchAt) / 1800f);
                solid(0xF20D0811); c.drawRect(0, 0, w, h, p);
                r.set(w / 2 - 19 * u, 22 * u, w / 2 + 19 * u, 60 * u);
                stroke(0x33FFFFFF, 1.2f); c.drawOval(r, p);
                stroke(0xFFE3A6E8, 1.2f); c.drawArc(r, -90, 360 * q, false, p);
                say(c, (int) (q * 100) + "%", w / 2, 43.5f * u, 7, WHITE, Paint.Align.CENTER);
                String step = q < .4f ? (focusOn() ? "Silencing notifications" : "Preparing") : q < .75f ? "Asking background apps to close" : "Opening " + name;
                say(c, step, w / 2, 73 * u, 4.5f, WHITE, Paint.Align.CENTER);
                say(c, ram, w / 2, 81 * u, 3.4f, PINK, Paint.Align.CENTER);
                if (q >= 1 && launchAt != Long.MAX_VALUE) { launchAt = Long.MAX_VALUE; post(MainActivity.this::launch); }
            }
            postInvalidateOnAnimation();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (launchAt != 0) return true;
            float x = e.getX(), y = e.getY();
            RectF hit = new RectF(card.left, card.bottom - 14 * u, toggle.right + 4 * u, card.bottom);
            int at = hit.contains(x, y) ? 3 : card.contains(x, y) ? 1 : boost.contains(x, y) ? 2 : 0;
            int action = e.getAction();
            if (action == MotionEvent.ACTION_DOWN) held = at;
            boolean down = action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE;
            press.to = down && held == 1 ? .97f : 1;
            push.to = down && held == 2 ? .93f : 1;
            tx.to = down ? (x / w - .5f) * 14 : 0;
            ty.to = down ? (.5f - y / h) * 10 : 0;
            if (action == MotionEvent.ACTION_UP && at == held) {
                if (at == 1 || (at == 2 && pkg == null)) picker();
                else if (at == 2) { launchAt = SystemClock.uptimeMillis(); optimize(); }
                else if (at == 3) toggleFocus();
            }
            return true;
        }
    }
}
