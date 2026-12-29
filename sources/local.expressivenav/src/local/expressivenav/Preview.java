package local.expressivenav;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.*;
import android.text.*;
import android.text.style.ClickableSpan;
import android.text.style.ReplacementSpan;
import android.view.View;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.ui.*;
import static local.expressivenav.ExpressiveNav.label;

/** NextGram renders info rows as link-aware TextViews. Keep interaction inside the row. */
final class Preview {
    final int[] pages;
    final boolean news, calls, dark, floating;
    final float d, cell, height;
    final SharedPreferences config;
    final PluginPreferences prefs;
    int selected, round;
    static int radius(int value) { return Math.max(0, Math.min(17,value)); }
    static int next(int value) { return value<5?5:value<11?11:value<17?17:0; }

    Preview(SettingsContext settings) {
        Context c=settings.plugin().require(AndroidHost.class).themedContext();
        config=c.getSharedPreferences("mainconfig",Context.MODE_PRIVATE);
        prefs=settings.preferences();
        round=radius(prefs.getInt("draftRadius",config.getInt("bubbleRadius",17)));
        PluginPreferences p=settings.preferences();
        news=p.getBoolean("news",false);
        calls=p.getBoolean("calls",false);
        floating=p.getBoolean("floating",false);
        pages=NavScreen.order(news,calls);
        Configuration cfg=c.getResources().getConfiguration();
        dark=(cfg.uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        d=c.getResources().getDisplayMetrics().density;
        cell=Math.max(36,Math.min(320,cfg.screenWidthDp-84)/(float)pages.length);
        height=p.getBoolean("tall",false)?80:64;
    }

    static void attach(SettingsSpec.Builder rows,SettingsContext settings) {
        Preview p=new Preview(settings);
        SpannableStringBuilder text=new SpannableStringBuilder();
        for(int i=0;i<p.pages.length;i++) p.add(text,i);
        text.append('\n');
        p.add(text,-1);
        text.append('\n');
        p.add(text,-2);
        rows.infoRow(text)
            .infoRow(label("Нажимайте на вкладки и сообщения. Нажатие на сообщение меняет скругление.",
                    "Tap tabs to preview selection. Tap a message to cycle its shape."))
            .buttonRow("saveShape",label("Применить форму ко всем чатам","Apply shape to all chats"),ctx->{
                int chosen=radius(ctx.preferences().getInt("draftRadius",p.config.getInt("bubbleRadius",17)));
                p.config.edit().putInt("bubbleRadius",chosen).apply();
                ctx.preferences().remove("draftRadius");
                ctx.preferences().apply();
                ctx.ui().showToast(label("Полностью перезапустите NextGram","Fully restart NextGram"));
            });
    }

    void add(SpannableStringBuilder text,int index) {
        int start=text.length();
        Tile tile=new Tile(index);
        text.append(tile.title).append(floating?"\u200b":"\u200c").append(height==64?"\u200b":"\u200c");
        text.setSpan(tile,start,text.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new ClickableSpan(){
            @Override public void onClick(View widget) {
                if(index>=0) selected=index;
                else {
                    round=next(round);
                    prefs.put("draftRadius",round);
                    prefs.apply();
                }
                widget.invalidate();
            }
            @Override public void updateDrawState(TextPaint paint) {}
        },start,text.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    final class Tile extends ReplacementSpan {
        final int pos;
        final String title;
        final Path off,on,shape=new Path();
        final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        final float w,h;
        Tile(int index) {
            pos=index;
            w=index<0?cell*pages.length:cell;
            h=index<0?48:height;
            if(index<0) {
                title=index==-1?label("Как тебе форма?","How does it look?"):label("Ещё вариант!","Another shape!");
                off=on=null;
                return;
            }
            int id=NavScreen.icon(pages[index],news,calls);
            title=new String[]{label("Чаты","Chats"),label("Контакты","Contacts"),label("Звонки","Calls"),
                label("Профиль","Profile"),label("Настройки","Settings"),label("Новости","News")}[id];
            off=Art.icon(id*2);
            on=Art.icon(id*2+1);
            float[] a=Art.CONTOURS[index%4];
            shape.moveTo(a[a.length-2],a[a.length-1]);
            for(int i=0;i<a.length;i+=6) shape.cubicTo(a[i],a[i+1],a[i+2],a[i+3],a[i+4],a[i+5]);
            shape.close();
        }
        @Override public int getSize(Paint p,CharSequence s,int start,int end,Paint.FontMetricsInt fm) {
            if(fm!=null) { fm.top=fm.ascent=-Math.round(h*d); fm.bottom=fm.descent=0; }
            return Math.round(w*d);
        }
        @Override public void draw(Canvas c,CharSequence s,int start,int end,float x,int top,int y,int bottom,Paint p) {
            c.save();
            c.translate(x,y-h*d);
            c.scale(d,d);
            ink.setTextAlign(Paint.Align.CENTER);
            int fg=dark?0xfffaf5ff:0xff2c1e42;
            if(pos<0) {
                ink.setTextSize(14);
                float width=Math.min(w,ink.measureText(title)+30);
                float left=pos==-1?0:w-width;
                ink.setColor(pos==-1?(dark?0xff393544:0xffe9e4f3):(dark?0xff514070:0xffd7c4ff));
                c.drawRoundRect(left,6,left+width,44,round,round,ink);
                ink.setColor(fg);
                c.drawText(title,left+width/2,30,ink);
            } else {
                ink.setColor(dark?0xff211f28:0xfff4effa);
                float r=floating?h/2:0;
                c.save();
                c.clipRect(0,0,w+.5f,h);
                c.drawRoundRect(pos==0?0:-r,0,pos==pages.length-1?w:w+r+1,h,r,r,ink);
                c.restore();
                c.translate(w/2,h/2-8);
                if(selected==pos) {
                    ink.setColor((dark?NavScreen.Item.DARK:NavScreen.Item.LIGHT)[pos%4]);
                    c.save();
                    c.scale(Math.min(28,w*.44f),17);
                    c.drawPath(shape,ink);
                    c.restore();
                }
                ink.setColor(fg);
                c.drawPath(selected==pos?on:off,ink);
                ink.setTypeface(selected==pos?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
                ink.setTextSize(11);
                if(ink.measureText(title)>w-6) ink.setTextSize(11*(w-6)/ink.measureText(title));
                c.drawText(title,0,h/2+1,ink);
            }
            c.restore();
        }
    }
}
