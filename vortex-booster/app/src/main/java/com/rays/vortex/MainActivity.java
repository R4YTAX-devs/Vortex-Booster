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
    @Override protected void onResume() { super.onResume(); stage.launchAt = 0; stage.introAt = SystemClock.uptimeMillis(); }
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
        g.setColor(0x33E89BEA); g.setStroke(dp(1), PINK); g.setCornerRadius(dp(6));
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

    void launch() {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) startActivity(i);
        else { Toast.makeText(this, "That game can't be opened. Pick another.", 0).show(); select(null); stage.launchAt = 0; }
    }

    class Stage extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path card = new Path(), btn = new Path(), seg = new Path();
        final RectF cardBox = new RectF(), btnBox = new RectF();
        long introAt, launchAt;
        float w, h, u;
        Stage(Context c) { super(c); }

        Path poly(Path path, float... a) {
            path.reset(); path.moveTo(a[0], a[1]);
            for (int i = 2; i < a.length; i += 2) path.lineTo(a[i], a[i + 1]);
            path.close(); return path;
        }
        void fill(Canvas c, Path path, int color) { p.setStyle(Paint.Style.FILL); p.setColor(color); c.drawPath(path, p); }
        void line(Canvas c, Path path, int color, float width) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width * u); p.setColor(color); c.drawPath(path, p);
        }
        void neon(Canvas c, Path path, int color) { line(c, path, color & 0x00FFFFFF | 0x33000000, 1.6f); line(c, path, color, .35f); }
        void say(Canvas c, String s, float x, float y, float size, int color, Paint.Align al) {
            p.setStyle(Paint.Style.FILL); p.setColor(color); p.setTextSize(size * u); p.setTextAlign(al);
            p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC));
            c.drawText(s, x, y, p);
        }

        @Override protected void onDraw(Canvas c) {
            w = getWidth(); h = getHeight(); u = h / 100;
            long now = SystemClock.uptimeMillis();
            float k = Math.min(1, (now - introAt) / 800f), away = (float) Math.pow(1 - k, 3);

            p.setShader(new LinearGradient(0, 0, w, h, new int[] { VOID, PLUM, VOID }, null, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(.2f * u); p.setColor(0x14E89BEA);
            for (float x = -h; x < w; x += 7 * u) c.drawLine(x, h, x + h, 0, p);
            Path s = new Path();
            fill(c, poly(s, 0, 8 * u, w * .09f, 26 * u, w * .09f, 66 * u, 0, 90 * u), 0x55572A66);
            neon(c, s, 0x88E89BEA);
            fill(c, poly(s, w, 8 * u, w * .91f, 26 * u, w * .91f, 66 * u, w, 90 * u), 0x55572A66);
            neon(c, s, 0x88E89BEA);

            // top tab
            c.save(); c.translate(0, -20 * u * away);
            fill(c, poly(s, w / 2 - 42 * u, 0, w / 2 + 42 * u, 0, w / 2 + 32 * u, 14 * u, w / 2 - 32 * u, 14 * u), 0xCC1A0E22);
            neon(c, s, PINK);
            p.setLetterSpacing(.25f);
            say(c, "VORTEX BOOSTER", w / 2, 9.5f * u, 6, PINK, Paint.Align.CENTER);
            p.setLetterSpacing(0);
            c.restore();

            // game card
            float l = w * .14f, r = w * .86f, t = 20 * u, b = 72 * u, cut = 7 * u;
            c.save(); c.translate(-w * away, 0);
            poly(card, l + cut, t, r, t, r, b - cut, r - cut, b, l, b, l, t + cut);
            cardBox.set(l, t, r, b);
            fill(c, card, 0x26F4EEF7);
            if (icon != null) {
                c.save(); c.clipPath(card);
                int cx = (int) (w * .63f), cy = (int) ((t + b) / 2), half = (int) (w * .27f);
                icon.setBounds(cx - half, cy - half, cx + half, cy + half);
                icon.setAlpha(55); icon.draw(c); icon.setAlpha(255);
                c.drawColor(0x33FF4FD8);
                c.restore();
                int x = (int) (l + 8 * u), size = (int) (24 * u), y = (int) (cy - size / 2);
                icon.setBounds(x, y, x + size, y + size); icon.draw(c);
                String label = name.length() > 22 ? name.substring(0, 21) + "…" : name;
                say(c, label, x + size + 6 * u, cy, 9, WHITE, Paint.Align.LEFT);
                say(c, "Tap to change game", x + size + 6 * u, cy + 9 * u, 4.5f, PINK, Paint.Align.LEFT);
            } else {
                say(c, "NO APP", w / 2, 46 * u, 13, WHITE, Paint.Align.CENTER);
                say(c, "Tap here to choose a game", w / 2, 57 * u, 5, PINK, Paint.Align.CENTER);
            }
            neon(c, card, PINK);
            PathMeasure m = new PathMeasure(card, true);
            float len = m.getLength(), from = (now % 3200) / 3200f * len, run = len * .16f;
            seg.reset();
            m.getSegment(from, Math.min(len, from + run), seg, true);
            if (from + run > len) m.getSegment(0, from + run - len, seg, true);
            line(c, seg, HOT, .9f);
            c.restore();

            // boost button
            float beat = (float) (Math.sin(now / 320.0) + 1) / 2;
            c.save(); c.translate(0, 30 * u * away);
            poly(btn, w / 2 - 30 * u, 77 * u, w / 2 + 30 * u, 77 * u, w / 2 + 42 * u, 95 * u, w / 2 - 42 * u, 95 * u);
            btnBox.set(w / 2 - 42 * u, 77 * u, w / 2 + 42 * u, 95 * u);
            if (pkg != null) line(c, btn, ((int) (30 + 60 * beat) << 24) | 0xFF4FD8, 1.5f + 2 * beat);
            fill(c, btn, pkg != null ? PINK : 0x55E89BEA);
            say(c, "BOOST", w / 2, 89 * u, 9, pkg != null ? VOID : WHITE, Paint.Align.CENTER);
            c.restore();

            if (launchAt > 0) {
                float q = Math.min(1, (now - launchAt) / 1200f);
                p.setStyle(Paint.Style.FILL); p.setColor(VOID);
                c.drawCircle(w / 2, 86 * u, Math.min(1, q * 2.5f) * (w + h), p);
                say(c, "Launching " + name, w / 2, 48 * u, 7, WHITE, Paint.Align.CENTER);
                p.setColor(PLUM); c.drawRect(w * .3f, 58 * u, w * .7f, 60 * u, p);
                p.setColor(HOT); c.drawRect(w * .3f, 58 * u, w * (.3f + .4f * q), 60 * u, p);
                if (q >= 1 && launchAt != Long.MAX_VALUE) { launchAt = Long.MAX_VALUE; post(MainActivity.this::launch); }
            }
            postInvalidateOnAnimation();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() != MotionEvent.ACTION_UP || launchAt != 0) return true;
            if (cardBox.contains(e.getX(), e.getY()) || (btnBox.contains(e.getX(), e.getY()) && pkg == null)) picker();
            else if (btnBox.contains(e.getX(), e.getY())) launchAt = SystemClock.uptimeMillis();
            return true;
        }
    }
}
