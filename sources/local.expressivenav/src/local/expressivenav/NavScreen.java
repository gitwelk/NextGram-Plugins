package local.expressivenav;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.os.Build;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.android.*;
import static local.expressivenav.ExpressiveNav.label;

final class NavScreen extends PluginScreenAdapter {
    private Bar bar;
    private static java.lang.ref.WeakReference<Bar> active = new java.lang.ref.WeakReference<>(null);
    static void refresh() {
        Bar view=active.get();
        if (view!=null && !view.stopped) view.configure();
    }
    @Override public View onCreateView(ScreenContext context) {
        bar = new Bar((MainNavigationScreenContext) context);
        active = new java.lang.ref.WeakReference<>(bar);
        return bar;
    }
    @Override public void onThemeChanged() { if (bar != null) bar.configure(); }
    @Override public void onResume() { if (bar != null) bar.configure(); }
    @Override public void onDestroyView() {
        if (active.get()==bar) active.clear();
        if (bar != null) bar.stop();
        bar = null;
    }

    // The host maps MainTab ordinals to pager positions, including when News is first.
    // Each entry is a host pager index. -1 opens the standalone settings screen.
    static int[] order(boolean news, boolean calls) {
        if (news) return new int[]{1,3,2,0};
        if (calls) return new int[]{0,1,2,3,-1};
        return new int[]{0,1,3,2};
    }

    static int icon(int page, boolean news, boolean calls) {
        if (page == -1) return 4;
        if (page == 3) return 3;
        if (page == 2) return calls && !news ? 2 : 4;
        if (news) return page == 0 ? 5 : 0;
        return page;
    }

    static float cornerRadius(boolean floating, int heightPx) {
        return floating ? heightPx * .5f : 0f;
    }

    static final class Bar extends LinearLayout implements ViewTreeObserver.OnPreDrawListener {
        final MainNavigationScreenContext host;
        final MainTab[] tabs = MainTab.values();
        final Item[] items = new Item[5];
        final PluginPreferences prefs;
        int[] pages;
        float fontScale;
        final float dp;
        boolean drag, floating, dark, tracking, stopped;
        int selected = -1, height, observed = -1;

        Bar(MainNavigationScreenContext host) {
            this(host.context(),host,host.plugin().storage().global(),host.isDark());
        }
        Bar(android.content.Context context, MainNavigationScreenContext host,
                PluginPreferences prefs, boolean dark) {
            super(context);
            this.prefs=prefs;
            this.dark=dark;
            this.host = host;
            dp = getResources().getDisplayMetrics().density;
            setOrientation(HORIZONTAL);
            setLayoutDirection(LAYOUT_DIRECTION_LTR);
            for (int i=0; i<items.length; i++) {
                final int index = i;
                Item child = items[i] = new Item(this, i);
                addView(child, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));
                child.setOnClickListener(v -> choose(index));
                child.setOnLongClickListener(v -> {
                    if (!drag || selected != index) return false;
                    tracking = true;
                    requestDisallowInterceptTouchEvent(true);
                    return true;
                });
            }
            configure();
        }

        void configure() {
            if (host!=null) dark = host.isDark();
            fontScale = getResources().getConfiguration().fontScale;
            drag = prefs.getBoolean("drag",true);
            floating = prefs.getBoolean("floating",false);
            height = Math.round(dp * (prefs.getBoolean("tall",false) ? 80 : 64));
            boolean news = prefs.getBoolean("news",false), calls = prefs.getBoolean("calls",false);
            pages = order(news,calls);
            observed=-1;
            String[] titles = {label("Чаты","Chats"), label("Контакты","Contacts"),
                    label("Звонки","Calls"), label("Профиль","Profile"),
                    label("Настройки","Settings"), label("Новости","News")};
            for (int i=0; i<items.length; i++) {
                if (i>=pages.length) { items[i].setVisibility(GONE); continue; }
                items[i].setVisibility(VISIBLE);
                int id = icon(pages[i], news, calls);
                items[i].setContentDescription(titles[id]);
                items[i].setIcons(id);
                items[i].invalidate();
            }
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(dark ? 0xff211f28 : 0xfff4effa);
            bg.setCornerRadius(cornerRadius(floating, height));
            setBackground(bg);
            setClipToOutline(floating);
            syncContainer();
            if (host==null) show(0);
            requestLayout();
        }

        @Override protected void onMeasure(int w, int h) {
            int bottom = Math.max(0, MeasureSpec.getSize(h)-height);
            if (getPaddingBottom()!=bottom) setPadding(0,0,0,bottom);
            super.onMeasure(w,h);
        }
        void show(int index) {
            if (selected == index) return;
            boolean animate = selected >= 0;
            selected = index;
            for (int i=0;i<items.length;i++) items[i].activate(i==index, animate);
        }
        void choose(int index) {
            if (host==null) { show(index); return; }
            if (pages[index]<0) {
                observed=-1;
                syncPage();
                host.openSettings();
                return;
            }
            show(index);
            host.selectTab(tabs[pages[index]]);
            removeCallbacks(resync);
            postDelayed(resync, 400);
        }
        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            if (!tracking) return super.dispatchTouchEvent(e);
            int i = Math.max(0,Math.min(pages.length-1,(int)(pages.length*e.getX()/Math.max(1,getWidth()))));
            int a = e.getActionMasked();
            if (a==MotionEvent.ACTION_MOVE) show(i);
            if (a==MotionEvent.ACTION_UP || a==MotionEvent.ACTION_CANCEL) {
                tracking = false;
                requestDisallowInterceptTouchEvent(false);
                if (a==MotionEvent.ACTION_UP) choose(i);
                else if (host!=null) resync.run();
                return super.dispatchTouchEvent(e);
            }
            return true;
        }

        private final Runnable resync = () -> {
            observed=-1;
            if (!stopped && !tracking) syncPage();
        };
        private void syncPage() {
            int current=host.currentTab().ordinal();
            if (current==observed) return;
            observed=current;
            for (int i=0;i<pages.length;i++) if (pages[i]==current) { show(i); break; }
        }
        @Override public boolean onPreDraw() {
            if (!stopped && !tracking && isShown()) syncPage();
            return true;
        }
        // NextGram paints an opaque background behind the replacement view.
        // Clip the dedicated navigation overlay to the same capsule.
        private static final ViewOutlineProvider CAPSULE = new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(),
                        cornerRadius(true, view.getHeight()));
            }
        };

        private void syncContainer() {
            if (host==null || !(getParent() instanceof ViewGroup)) return;
            ViewGroup container = (ViewGroup) getParent();
            if (container.getChildCount() != 1 || container.getChildAt(0) != this) return;
            if (floating) {
                container.setOutlineProvider(CAPSULE);
                container.setClipToOutline(true);
                container.invalidateOutline();
            } else if (container.getOutlineProvider() == CAPSULE) {
                container.setClipToOutline(false);
                container.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            }
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            syncContainer();
            if (host!=null && !stopped) getViewTreeObserver().addOnPreDrawListener(this);
        }
        @Override protected void onDetachedFromWindow() {
            removeCallbacks(resync);
            if (host!=null && getViewTreeObserver().isAlive()) getViewTreeObserver().removeOnPreDrawListener(this);
            tracking=false;
            super.onDetachedFromWindow();
        }
        void stop() {
            stopped=true;
            removeCallbacks(resync);
            if (host!=null && getViewTreeObserver().isAlive()) getViewTreeObserver().removeOnPreDrawListener(this);
            for (Item item:items) item.cancel();
        }
    }


    static final class Item extends View {
        static final int[] LIGHT={0xffe7dbff,0xffbceee5,0xffffd9df,0xffffe3ac};
        static final int[] DARK={0xff543c80,0xff0b514a,0xff703446,0xff604411};
        static final Typeface MEDIUM=Typeface.create("sans-serif-medium",Typeface.NORMAL);
        final Bar bar;
        final int slot;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path shape=new Path();
        Path outline, filled;
        float progress;
        ValueAnimator anim;

        Item(Bar bar,int slot) {
            super(bar.getContext());
            this.bar=bar;
            this.slot=slot%Art.CONTOURS.length;
            float[] a=Art.CONTOURS[this.slot];
            shape.moveTo(a[a.length-2],a[a.length-1]);
            for(int i=0;i<a.length;i+=6) shape.cubicTo(a[i],a[i+1],a[i+2],a[i+3],a[i+4],a[i+5]);
            shape.close();
            setFocusable(true);
            paint.setTextAlign(Paint.Align.CENTER);
        }
        @Override public CharSequence getAccessibilityClassName() { return "android.widget.Button"; }
        int iconId=-1;
        void setIcons(int id) {
            if (id==iconId) return;
            iconId=id;
            outline=Art.icon(id*2);
            filled=Art.icon(id*2+1);
        }
        void cancel() { if (anim!=null) anim.cancel(); }
        void activate(boolean active,boolean animate) {
            setSelected(active);
            cancel();
            float end=active?1:0;
            if (!animate || (Build.VERSION.SDK_INT>=26 && !ValueAnimator.areAnimatorsEnabled())) {
                progress=end; invalidate(); return;
            }
            if (progress==end) return;
            anim=ValueAnimator.ofFloat(progress,end);
            anim.setDuration(active?360:180);
            anim.setInterpolator(new OvershootInterpolator(active?1.8f:0f));
            anim.addUpdateListener(a->{progress=(float)a.getAnimatedValue(); invalidate();});
            anim.start();
        }
        @Override protected void onDetachedFromWindow() {
            cancel(); progress=isSelected()?1:0; super.onDetachedFromWindow();
        }
        @Override protected void onDraw(Canvas c) {
            float d=bar.dp, w=getWidth()/d, h=getHeight()/d;
            float t=Math.max(0,Math.min(1,progress));
            int ink=bar.dark?0xfff7edff:0xff251b35;
            int muted=bar.dark?0xffcec6d8:0xff514b5c;
            c.save();
            c.scale(d,d);
            c.translate(w/2,h/2-8);
            float squeeze=isPressed()?.90f:1;
            c.save();
            c.scale(squeeze,squeeze);
            if (t>0 || isPressed() || isFocused()) {
                paint.setColor((bar.dark?DARK:LIGHT)[slot]);
                paint.setAlpha((int)(255*Math.max(t,isPressed()||isFocused()?.55f:0)));
                c.save();
                c.rotate((1-progress)*-22);
                c.scale(Math.min(w*.43f,20+10*progress),14+Math.min(6,h/2-28)*progress);
                c.drawPath(shape,paint);
                c.restore();
            }
            paint.setColor(t>.5f?ink:muted);
            float size=1+.08f*progress;
            c.scale(size,size);
            c.drawPath(t>.5f?filled:outline,paint);
            c.restore();
            String name=getContentDescription().toString();
            paint.setTypeface(isSelected()?Typeface.DEFAULT_BOLD:MEDIUM);
            paint.setTextSize(Math.min(14,12*bar.fontScale));
            float measured=paint.measureText(name);
            if (measured>w-6 && w>6) paint.setTextSize(paint.getTextSize()*(w-6)/measured);
            c.drawText(name,0,h/2+4-paint.descent(),paint);
            c.restore();
        }
    }
}
