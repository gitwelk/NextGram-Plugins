package org.telegram.messenger.time;

import java.text.FieldPosition;
import java.text.Format;
import java.text.ParsePosition;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Compile-time stub for the host's kept class org.telegram.messenger.time.FastDateFormat.
 * It is not packaged into the plugin.
 */
public class FastDateFormat extends Format {
    protected FastDateFormat(String pattern, TimeZone timeZone, Locale locale) {
        throw new UnsupportedOperationException();
    }

    protected FastDateFormat(String pattern, TimeZone timeZone, Locale locale, Date centuryStart) {
        throw new UnsupportedOperationException();
    }

    public static FastDateFormat getInstance(String pattern, TimeZone timeZone, Locale locale) {
        throw new UnsupportedOperationException();
    }

    @Override
    public StringBuffer format(Object obj, StringBuffer toAppendTo, FieldPosition pos) {
        throw new UnsupportedOperationException();
    }

    public String format(long millis) {
        throw new UnsupportedOperationException();
    }

    public String format(Date date) {
        throw new UnsupportedOperationException();
    }

    public String format(Calendar calendar) {
        throw new UnsupportedOperationException();
    }

    public StringBuffer format(long millis, StringBuffer buf) {
        throw new UnsupportedOperationException();
    }

    public StringBuffer format(Date date, StringBuffer buf) {
        throw new UnsupportedOperationException();
    }

    public StringBuffer format(Calendar calendar, StringBuffer buf) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Object parseObject(String source, ParsePosition pos) {
        throw new UnsupportedOperationException();
    }

    public String getPattern() {
        throw new UnsupportedOperationException();
    }

    public TimeZone getTimeZone() {
        throw new UnsupportedOperationException();
    }

    public Locale getLocale() {
        throw new UnsupportedOperationException();
    }
}
