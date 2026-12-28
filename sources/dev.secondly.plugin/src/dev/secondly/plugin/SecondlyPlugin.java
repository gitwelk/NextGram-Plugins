package dev.secondly.plugin;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import dalvik.system.DexFile;
import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.plugin.v1.ui.SettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsScreenFactory;
import org.telegram.messenger.time.FastDateFormat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.text.Format;
import java.util.ArrayList;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Adds seconds to message time and (independently) to online / last seen time.
 * The release app is obfuscated by R8, so formatters are found by their shape and output,
 * not by field or method names.
 */
public final class SecondlyPlugin extends AbstractNextGramPlugin implements Runnable {
    private static final String VERSION = "1.2.0";

    private Handler handler;
    private volatile boolean stopped;
    private Application app;
    private PluginContext context;
    private PluginPreferences preferences;
    private final SettingsState state = new SettingsState();
    private final ArrayList<Field> holders = new ArrayList<Field>(); // static singleton fields
    private final ArrayList<Change> changes = new ArrayList<Change>();
    private final Map<String, Set<String>> presenceByClass = new HashMap<String, Set<String>>();
    private final StringBuilder log = new StringBuilder();
    private int ticks;
    private boolean loggedWorking;
    private boolean loggedFailure;

    @Override
    public void onLoad(PluginContext context) {
        this.context = context;
        this.preferences = context.storage().global();
        state.load(preferences);
        registerSettings(context);
        context.logger().info("Secondly %s loaded", VERSION);
        stopped = false;
        handler = new Handler(Looper.getMainLooper());
        new Thread(this, "secondly").start();
    }

    private void registerSettings(PluginContext context) {
        try {
            context.contributions().addSettingsEntry(
                    SettingsEntry.builder("settings")
                            .title(LocalizedText.of("Secondly"))
                            .subtitle(LocalizedText.of("Секунды в сообщениях и времени в сети"))
                            .icon(IconRef.asset("assets/icon.png"))
                            .screen(new SettingsScreenFactory() {
                                @Override
                                public SettingsScreen create() {
                                    return new SecondlySettingsScreen(SecondlyPlugin.this);
                                }
                            })
                            .build()
            );
        } catch (Throwable t) {
            context.logger().error("Не удалось зарегистрировать настройки Secondly", t);
        }
    }

    void refreshSettings(PluginPreferences source) {
        if (source != null) {
            state.load(source);
        } else if (preferences != null) {
            state.load(preferences);
        }
    }

    @Override
    public void onUnload() {
        if (handler == null) {
            restore();
            return;
        }
        stopped = true;
        handler.removeCallbacks(this);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            restore();
        } else {
            handler.post(this);
        }
    }

    @Override
    public void run() {
        if (Looper.myLooper() != Looper.getMainLooper()) { // background: find the classes once
            search();
            handler.post(this);
            return;
        }
        if (stopped) {
            restore();
            return;
        }
        refreshSettings(preferences);
        try {
            apply();
        } catch (Throwable t) {
            note("apply: " + t);
        }
        ticks = ticks + 1;
        if (!loggedWorking && !changes.isEmpty()) {
            loggedWorking = true;
            if (context != null) {
                context.logger().info(
                        "Secondly %s загружен и работает (сообщения: %s, сеть: %s)",
                        VERSION,
                        state.messageSeconds() ? "секунды" : "без секунд",
                        state.onlineSeconds() ? "секунды" : "без секунд"
                );
            }
        } else if (!loggedWorking && !loggedFailure && ticks >= 10) {
            loggedFailure = true;
            if (context != null) {
                context.logger().error("Secondly не нашёл форматтер времени: " + log.toString().trim(), null);
            }
        }
        handler.postDelayed(this, 2000L);
    }

    private void search() {
        try {
            app = (Application) Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication", (Class<?>[]) null).invoke(null, (Object[]) null);
            try {
                consider(Class.forName("org.telegram.messenger.LocaleController"));
            } catch (ClassNotFoundException e) {
                note("LocaleController renamed");
            }
            if (holders.isEmpty()) scan();
        } catch (Throwable t) {
            note("search: " + t);
        }
        note("candidates: " + holders.size());
    }

    private void scan() throws Exception {
        Enumeration<String> names = new DexFile(app.getApplicationInfo().sourceDir).entries();
        ClassLoader loader = app.getClassLoader();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            if (name.startsWith("android") || name.startsWith("java")
                    || name.startsWith("kotlin") || name.startsWith("com.google")) continue;
            try {
                consider(Class.forName(name, false, loader));
            } catch (Throwable ignored) {
                // some classes cannot be loaded on this device
            }
        }
    }

    /** LocaleController: a singleton holding many date formatters. */
    private void consider(Class<?> c) {
        int formats = 0;
        Field self = null;
        Field[] fields = c.getDeclaredFields();
        for (int i = 0; i < fields.length; i++) {
            boolean isStatic = Modifier.isStatic(fields[i].getModifiers());
            if (isStatic && fields[i].getType() == c) self = fields[i];
            if (!isStatic && isFormat(fields[i].getType())) formats++;
        }
        if (formats >= 4 && self != null) {
            self.setAccessible(true);
            holders.add(self);
            presenceByClass.put(c.getName(), findPresenceMethods(c));
            note("holder " + c.getName() + " formats=" + formats);
        }
    }

    /** Methods that can format an online / last seen time carry a boolean[] argument. */
    private static Set<String> findPresenceMethods(Class<?> c) {
        Set<String> names = new HashSet<String>();
        try {
            Method[] methods = c.getDeclaredMethods();
            for (int i = 0; i < methods.length; i++) {
                Method method = methods[i];
                if (method.getReturnType() != String.class) continue;
                Class<?>[] params = method.getParameterTypes();
                for (int j = 0; j < params.length; j++) {
                    if (params[j] == boolean[].class) {
                        names.add(method.getName());
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
            // fall back to caller-class detection
        }
        return names;
    }

    private static boolean isFormat(Class<?> type) {
        if (!Format.class.isAssignableFrom(type)) return false;
        String n = type.getName();
        return !n.startsWith("java.") && !n.startsWith("android.");
    }

    private void apply() throws Exception {
        Date sample = new Date(101, 1, 3, 13, 47, 29);
        for (int i = 0; i < holders.size(); i++) {
            Object owner = holders.get(i).get(null);
            if (owner == null) continue;
            Field[] fields = owner.getClass().getDeclaredFields();
            for (int j = 0; j < fields.length; j++) replace(fields[j], owner, sample);
        }
    }

    private void replace(Field f, Object owner, Date sample) throws Exception {
        if (Modifier.isStatic(f.getModifiers()) || !isFormat(f.getType())) return;
        f.setAccessible(true);
        Object current = f.get(owner);
        if (current == null || current instanceof ChoiceDateFormat) return;
        if (!(current instanceof FastDateFormat)) return;
        FastDateFormat stock = (FastDateFormat) current;
        String pattern = stock.getPattern();
        if (!isTimeOnlyPattern(pattern)) return;
        String secondsPattern = addSeconds(pattern);
        if (secondsPattern == null) return;
        FastDateFormat withSeconds;
        try {
            withSeconds = FastDateFormat.getInstance(secondsPattern, stock.getTimeZone(), stock.getLocale());
        } catch (Throwable t) {
            note("seconds formatter: " + t);
            return;
        }
        if (withSeconds == null || withSeconds.format(sample).equals(stock.format(sample))) {
            note("seconds formatter did not change " + pattern);
            return;
        }
        String className = owner.getClass().getName();
        Set<String> presenceMethods = presenceByClass.get(className);
        if (presenceMethods == null) {
            presenceMethods = new HashSet<String>();
            presenceByClass.put(className, presenceMethods);
        }
        ChoiceDateFormat wrapper = new ChoiceDateFormat(
                stock, withSeconds, state, className, presenceMethods);
        f.set(owner, wrapper);
        recordChange(f, owner, stock, wrapper);
        note("replaced " + f.getName() + ": " + pattern + " -> " + secondsPattern);
    }

    /** True for the time-only "HH:mm" / "h:mm a" style formatters used for messages and presence. */
    private static boolean isTimeOnlyPattern(String pattern) {
        if (pattern == null || pattern.length() == 0) return false;
        boolean hour = false;
        boolean minute = false;
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '\'') return false; // literals such as "'Send today at' HH:mm" are not clock-only
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                if (c == 'H' || c == 'h' || c == 'K' || c == 'k') {
                    hour = true;
                } else if (c == 'm') {
                    minute = true;
                } else if (c != 'a') {
                    // date tokens (y, M, d, D, E), seconds (s), etc.
                    return false;
                }
            }
        }
        return hour && minute;
    }

    private static String addSeconds(String pattern) {
        int at = pattern.indexOf('m');
        if (at < 0) return null;
        int end = at;
        while (end < pattern.length() && pattern.charAt(end) == 'm') end++;
        return pattern.substring(0, end) + ":ss" + pattern.substring(end);
    }

    private void recordChange(Field f, Object owner, FastDateFormat stock, ChoiceDateFormat wrapper) {
        for (int i = 0; i < changes.size(); i++) {
            Change c = changes.get(i);
            if (c.field.equals(f) && c.owner == owner) {
                c.stock = stock;
                c.wrapper = wrapper;
                return;
            }
        }
        Change c = new Change();
        c.field = f;
        c.owner = owner;
        c.stock = stock;
        c.wrapper = wrapper;
        changes.add(c);
    }

    private void restore() {
        for (int i = 0; i < changes.size(); i++) {
            Change c = changes.get(i);
            try {
                if (c.field.get(c.owner) == c.wrapper) c.field.set(c.owner, c.stock);
            } catch (Throwable ignored) {
                // nothing to restore
            }
        }
        changes.clear();
    }

    private void note(String line) {
        if (log.indexOf(line) < 0) log.append(line).append('\n');
    }

    private static final class Change {
        Field field;
        Object owner;
        FastDateFormat stock;
        ChoiceDateFormat wrapper;
    }
}
