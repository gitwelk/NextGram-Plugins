package dev.secondly.plugin;

import org.telegram.messenger.time.FastDateFormat;

import java.text.FieldPosition;
import java.util.Calendar;
import java.util.Date;
import java.util.Set;

/**
 * Picks between the stock day formatter and its seconds variant on every call.
 * Calls made from LocaleController (last seen / online status) follow the online switch;
 * direct call sites such as message bubbles follow the message switch.
 */
final class ChoiceDateFormat extends FastDateFormat {
    private final FastDateFormat plain;
    private final FastDateFormat withSeconds;
    private final SettingsState state;
    private final String localeControllerClass;
    private final Set<String> presenceMethods;

    ChoiceDateFormat(
            FastDateFormat plain,
            FastDateFormat withSeconds,
            SettingsState state,
            String localeControllerClass,
            Set<String> presenceMethods
    ) {
        super(plain.getPattern(), plain.getTimeZone(), plain.getLocale());
        this.plain = plain;
        this.withSeconds = withSeconds;
        this.state = state;
        this.localeControllerClass = localeControllerClass;
        this.presenceMethods = presenceMethods;
    }

    private FastDateFormat choose() {
        boolean messages = state.messageSeconds();
        boolean online = state.onlineSeconds();
        if (messages == online) {
            return messages ? withSeconds : plain;
        }
        boolean presence = isPresenceCall();
        return presence ? (online ? withSeconds : plain) : (messages ? withSeconds : plain);
    }

    private boolean isPresenceCall() {
        StackTraceElement[] frames = Thread.currentThread().getStackTrace();
        boolean inLocaleController = false;
        for (int i = 2; i < frames.length; i++) {
            StackTraceElement frame = frames[i];
            if (!localeControllerClass.equals(frame.getClassName())) continue;
            inLocaleController = true;
            if (presenceMethods.isEmpty() || presenceMethods.contains(frame.getMethodName())) {
                return true;
            }
        }
        // If the presence method was inlined away, fall back to the caller class.
        return inLocaleController && presenceMethods.isEmpty();
    }

    @Override
    public StringBuffer format(Object obj, StringBuffer toAppendTo, FieldPosition pos) {
        return choose().format(obj, toAppendTo, pos);
    }

    @Override
    public String format(long millis) {
        return choose().format(millis);
    }

    @Override
    public String format(Date date) {
        return choose().format(date);
    }

    @Override
    public String format(Calendar calendar) {
        return choose().format(calendar);
    }

    @Override
    public StringBuffer format(long millis, StringBuffer buf) {
        return choose().format(millis, buf);
    }

    @Override
    public StringBuffer format(Date date, StringBuffer buf) {
        return choose().format(date, buf);
    }

    @Override
    public StringBuffer format(Calendar calendar, StringBuffer buf) {
        return choose().format(calendar, buf);
    }
}
