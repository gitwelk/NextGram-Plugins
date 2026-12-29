package local.expressivenav;

import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.WeakHashMap;
import dev.nextgram.plugin.internal.InternalHost;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.*;
import dev.nextgram.plugin.v1.ui.DialogSpec;
import static local.expressivenav.ExpressiveNav.label;

final class ReadHeader implements SlotContribution {
    private static final WeakHashMap<FrameLayout,Boolean> views=new WeakHashMap<>();
    public String id() { return "mark-read"; }
    public SlotSpec spec() { return SlotSpec.wrapContent(); }

    static void refresh(boolean enabled) {
        for(FrameLayout v:views.keySet()) v.setVisibility(enabled?View.VISIBLE:View.GONE);
    }
    static boolean enabled(PluginContext p) {
        return p.storage().global().getBoolean("readAll",false);
    }
    @Override public View createView(SlotContext slot) {
        FrameLayout row=new FrameLayout(slot.context());
        int size=Math.round(48*row.getResources().getDisplayMetrics().density);
        TextView check=new TextView(row.getContext());
        check.setText("✓");
        check.setTextSize(25);
        check.setTypeface(Typeface.DEFAULT_BOLD);
        check.setGravity(Gravity.CENTER);
        check.setTextColor(0xff352357);
        check.setContentDescription(label("Прочитать все чаты","Mark all chats as read"));
        GradientDrawable chip=new GradientDrawable();
        chip.setColor(0xffe7dbff);
        chip.setCornerRadius(size*.4f);
        check.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x336344aa),
                new InsetDrawable(chip,size/12),null));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(size,size,Gravity.END);
        lp.setMarginEnd(size/6);
        row.addView(check,lp);
        views.put(row,true);
        row.setVisibility(enabled(slot.plugin())?View.VISIBLE:View.GONE);
        check.setOnClickListener(v->confirm(slot,v));
        return row;
    }

    private static void confirm(SlotContext slot,View button) {
        PluginContext p=slot.plugin();
        int account=slot.account();
        if(!allowed(p)) return;
        p.ui().showDialog(DialogSpec.builder()
                .title(label("Прочитать все чаты?","Mark all chats as read?"))
                .message(label("Все непрочитанные чаты этого аккаунта, включая архив и секретные чаты. Могут быть отправлены отметки о прочтении.",
                        "Includes archived and secret chats in this account. Read receipts may be sent."))
                .negative(label("Отмена","Cancel"),()->{})
                .positive(label("Прочитать всё","Mark all read"),()->button.post(()->{
                    if(!button.isAttachedToWindow() || !button.isShown() ||
                            slot.account()!=account || !allowed(p)) return;
                    try {
                        // Host-specific bulk operation. No dialog list or message bodies enter the plugin.
                        org.telegram.messenger.MessagesStorage.getInstance(account).readAllDialogs(-1);
                        p.ui().showToast(label("Запрос отправлен","Read request submitted"));
                    } catch(LinkageError | RuntimeException unsupported) {
                        p.ui().showToast(label("Эта сборка не поддерживает действие","Unsupported NextGram build"));
                    }
                })).build());
    }

    private static boolean allowed(PluginContext p) {
        if(!enabled(p)) return false;
        try {
            p.permissions().require("ui.chatlist");
            p.permissions().require("telegram.actions");
            p.permissions().require("internal.access");
            p.require(InternalHost.class);
            return true;
        } catch(RuntimeException | LinkageError unavailable) {
            p.ui().showToast(label("Проверьте разрешения Material Tools и доступ к внутреннему API",
                    "Check Material Tools permissions and internal API access"));
            return false;
        }
    }
}
