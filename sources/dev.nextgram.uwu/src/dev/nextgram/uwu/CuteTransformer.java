package dev.nextgram.uwu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.nextgram.plugin.v1.snapshots.MessageEntity;

/**
 * Turns plain text into a cute UwU style while keeping protected ranges and
 * formatting entities intact.
 */
final class CuteTransformer {

    private static final int MAX_MESSAGE_LENGTH = 4096;

    private static final int SALT_DISTORT = 0x1B873593;
    private static final int SALT_STUTTER = 0x85EBCA6B;
    private static final int SALT_PREFIX = 0xC2B2AE35;
    private static final int SALT_SUFFIX = 0x27D4EB2F;

    private static final String[] SUFFIX_TIER_1 = {
            " ~", " :3", " \u2661"
    };
    private static final String[] SUFFIX_TIER_2 = {
            " :3", " uwu", " UwU", " >w<", " ^^", " ~\u2661"
    };
    private static final String[] SUFFIX_TIER_3 = {
            " UwU", " OwO", " :3~", " (\u25d5\u203f\u25d5)", " >w<", " nyaa~", " \u2661~"
    };
    private static final String[] PREFIX_TIER_4 = {
            "\u2728 ", "\u2661 ", "\ud83c\udf38 ", "\u2727 "
    };
    private static final String[] SUFFIX_TIER_4 = {
            " :3 \u2661", " ~ UwU", " OwO ~", " (\u25d5\u203f\u25d5) \u2661", " >w< \u2728"
    };
    private static final String[] PREFIX_TIER_5 = {
            "\u2728 ", "\u2661 ", "\ud83c\udf38 ", "\u2727\uff65\uff9f: *\u2727 "
    };
    private static final String[] SUFFIX_TIER_5 = {
            " *:\uff65\uff9f\u2727 UwU \u2661",
            " ~ nyaa OwO \u2728",
            " (\uff61\u2665\u203f\u2665\uff61) \u2661",
            " :3 \u2728 ~",
            " >w< \u2661 ~"
    };

    /** Ranges that must stay literal: links, contacts, commands, code and similar. */
    private static final Pattern PROTECTED_TEXT = Pattern.compile(
            "(?:https?://|www\\.|t\\.me/|telegram\\.me/)\\S+"
                    + "|(?<![\\p{L}\\p{N}_])[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"
                    + "|(?<![\\p{L}\\p{N}_])@[A-Za-z0-9_]{2,}"
                    + "|(?<![\\p{L}\\p{N}_])#[\\p{L}\\p{N}_]+"
                    + "|(?s:```.*?```)"
                    + "|(?s:`[^`\\n]*`)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final Pattern BOT_COMMAND = Pattern.compile(
            "/[A-Za-z][A-Za-z0-9_]{0,63}(?:@[A-Za-z0-9_]{2,})?(?:\\s|$)");

    private static final Set<String> STUTTER_SKIP = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    "the", "and", "for", "are", "but", "not", "you", "your", "this", "that",
                    "with", "have", "what", "when", "where", "which", "they", "them", "then",
                    "than", "from", "just", "very", "some", "were", "will", "would", "could",
                    "should", "about", "because", "there", "here", "been", "being", "into",
                    "over", "under", "also", "only", "like",
                    "\u0447\u0442\u043e", "\u043a\u0430\u043a", "\u044d\u0442\u043e",
                    "\u0434\u043b\u044f", "\u043f\u0440\u0438", "\u043d\u0430\u0434",
                    "\u043f\u043e\u0434", "\u0431\u0435\u0437", "\u0438\u043b\u0438",
                    "\u0435\u0441\u043b\u0438", "\u043a\u043e\u0433\u0434\u0430",
                    "\u0442\u043e\u0433\u0434\u0430", "\u043f\u043e\u043a\u0430",
                    "\u0443\u0436\u0435", "\u0435\u0449\u0451", "\u0435\u0449\u0435",
                    "\u0442\u043e\u0436\u0435", "\u0442\u043e\u043b\u044c\u043a\u043e",
                    "\u043e\u0447\u0435\u043d\u044c", "\u043c\u043e\u0436\u043d\u043e",
                    "\u043d\u0443\u0436\u043d\u043e", "\u0431\u0443\u0434\u0435\u0442",
                    "\u0431\u044b\u043b\u043e", "\u0431\u044b\u043b\u0438")));

    private CuteTransformer() {
    }

    static Result transform(String text, List<MessageEntity> entities, int percent) {
        if (text == null || text.isEmpty() || percent <= 0 || text.length() > MAX_MESSAGE_LENGTH) {
            return null;
        }

        int length = text.length();
        int bodyStart = 0;
        while (bodyStart < length && Character.isWhitespace(text.charAt(bodyStart))) {
            bodyStart++;
        }
        int bodyEnd = length;
        while (bodyEnd > bodyStart && Character.isWhitespace(text.charAt(bodyEnd - 1))) {
            bodyEnd--;
        }
        if (bodyStart >= bodyEnd) {
            return null;
        }

        Matcher command = BOT_COMMAND.matcher(text);
        command.region(bodyStart, bodyEnd);
        if (command.lookingAt()) {
            return null;
        }

        int tier = tier(percent);
        boolean[] locked = new boolean[length];
        markProtectedRanges(text, entities, locked);

        String prefix = prefix(tier, text);
        String suffix = suffix(tier, text);

        StringBuilder out = new StringBuilder(length + prefix.length() + suffix.length() + 32);
        int[] boundary = new int[length + 1];

        out.append(text, 0, bodyStart);
        for (int index = 0; index < bodyStart; index++) {
            boundary[index] = index;
        }
        out.append(prefix);
        boundary[bodyStart] = out.length();

        int cursor = bodyStart;
        while (cursor < bodyEnd) {
            if (locked[cursor]) {
                int runStart = cursor;
                while (cursor < bodyEnd && locked[cursor]) {
                    cursor++;
                }
                appendRaw(out, boundary, text, runStart, cursor);
                continue;
            }

            int codePoint = text.codePointAt(cursor);
            if (Character.isLetter(codePoint)) {
                int wordStart = cursor;
                cursor += Character.charCount(codePoint);
                while (cursor < bodyEnd && !locked[cursor]) {
                    int next = text.codePointAt(cursor);
                    if (Character.isLetter(next)) {
                        cursor += Character.charCount(next);
                    } else if ((next == '\'' || next == '\u2019') && cursor > wordStart) {
                        int after = cursor + Character.charCount(next);
                        if (after < bodyEnd && !locked[after]
                                && Character.isLetter(text.codePointAt(after))) {
                            cursor = after;
                        } else {
                            break;
                        }
                    } else {
                        break;
                    }
                }
                String word = text.substring(wordStart, cursor);
                String replacement = transformWord(word, wordStart, tier);
                if (replacement.equals(word)) {
                    appendRaw(out, boundary, text, wordStart, cursor);
                } else {
                    appendReplacement(out, boundary, wordStart, cursor, replacement);
                }
                continue;
            }

            int next = cursor + Character.charCount(codePoint);
            appendRaw(out, boundary, text, cursor, next);
            cursor = next;
        }

        boundary[bodyEnd] = out.length();
        out.append(suffix);
        int tailStart = out.length();
        out.append(text, bodyEnd, length);
        for (int index = bodyEnd + 1; index <= length; index++) {
            boundary[index] = tailStart + (index - bodyEnd);
        }

        if (out.length() > MAX_MESSAGE_LENGTH) {
            return null;
        }

        List<MessageEntity> remapped = remapEntities(entities, boundary, length, out.length());
        return new Result(out.toString(), remapped);
    }

    private static int tier(int percent) {
        if (percent <= 20) {
            return 1;
        }
        if (percent <= 40) {
            return 2;
        }
        if (percent <= 60) {
            return 3;
        }
        if (percent <= 80) {
            return 4;
        }
        return 5;
    }

    private static void markProtectedRanges(String text, List<MessageEntity> entities, boolean[] locked) {
        int length = text.length();
        if (entities != null) {
            for (MessageEntity entity : entities) {
                if (entity == null || !isProtectedEntity(entity.type())) {
                    continue;
                }
                if (entity.offset() < 0 || entity.length() <= 0) {
                    continue;
                }
                long endLong = (long) entity.offset() + entity.length();
                int start = Math.min(length, entity.offset());
                int end = (int) Math.min(length, endLong);
                for (int index = start; index < end; index++) {
                    locked[index] = true;
                }
            }
        }
        Matcher matcher = PROTECTED_TEXT.matcher(text);
        while (matcher.find()) {
            int start = matcher.start();
            int end = matcher.end();
            for (int index = start; index < end && index < length; index++) {
                locked[index] = true;
            }
        }
    }

    private static boolean isProtectedEntity(MessageEntity.Type type) {
        return type == MessageEntity.Type.CODE
                || type == MessageEntity.Type.PRE
                || type == MessageEntity.Type.TEXT_URL
                || type == MessageEntity.Type.URL
                || type == MessageEntity.Type.EMAIL
                || type == MessageEntity.Type.PHONE
                || type == MessageEntity.Type.MENTION
                || type == MessageEntity.Type.HASHTAG
                || type == MessageEntity.Type.CASHTAG
                || type == MessageEntity.Type.BOT_COMMAND
                || type == MessageEntity.Type.CUSTOM_EMOJI
                || type == MessageEntity.Type.OTHER;
    }

    private static String prefix(int tier, String text) {
        if (tier == 4) {
            return pick(PREFIX_TIER_4, text, SALT_PREFIX);
        }
        if (tier == 5) {
            return pick(PREFIX_TIER_5, text, SALT_PREFIX);
        }
        return "";
    }

    private static String suffix(int tier, String text) {
        switch (tier) {
            case 1:
                return pick(SUFFIX_TIER_1, text, SALT_SUFFIX);
            case 2:
                return pick(SUFFIX_TIER_2, text, SALT_SUFFIX);
            case 3:
                return pick(SUFFIX_TIER_3, text, SALT_SUFFIX);
            case 4:
                return pick(SUFFIX_TIER_4, text, SALT_SUFFIX);
            default:
                return pick(SUFFIX_TIER_5, text, SALT_SUFFIX);
        }
    }

    private static String pick(String[] options, String text, int salt) {
        int value = hash(text, text.length(), salt);
        return options[value % options.length];
    }

    private static String transformWord(String word, int start, int tier) {
        String lower = word.toLowerCase(Locale.ROOT);
        String result = substitute(lower, tier);
        if (result != null) {
            result = matchCase(word, result);
        } else {
            result = word;
            if (tier >= 2 && word.length() >= 2 && distortChance(lower, start, tier)) {
                result = uwuLetters(word);
            }
        }

        if (tier >= 2 && shouldStutter(lower, result, start, tier)) {
            int first = word.codePointAt(0);
            result = word.substring(0, Character.charCount(first)) + "-" + result;
        }
        return result;
    }

    private static String substitute(String lower, int tier) {
        switch (lower) {
            case "you":
                return "u";
            case "your":
            case "you're":
            case "you\u2019re":
            case "youre":
                return "ur";
            case "hello":
                return "hewwo";
            case "hi":
            case "hey":
                return "hai";
            case "please":
                return "pwease";
            case "thanks":
                return "thankies";
            case "thank":
                return "fank";
            case "sorry":
                return "sowwy";
            case "love":
                return "wuv";
            case "cute":
                return "kawaii";
            case "cool":
                return "kewl";
            case "good":
                return "gud";
            case "great":
                return "gweat";
            case "what":
                return "wut";
            case "that":
                return "dat";
            case "this":
                return "dis";
            case "there":
                return "dewe";
            case "they":
                return "dey";
            case "them":
                return "dem";
            case "then":
                return "den";
            case "with":
                return "wif";
            case "without":
                return "wifout";
            case "have":
                return "hav";
            case "want":
                return "wanna";
            case "little":
                return "widdle";
            case "some":
                return "sum";
            case "because":
                return "cuz";
            case "okay":
            case "ok":
                return "oki";
            case "yes":
                return "ye";
            case "no":
                return "nu";
            case "cat":
                return "kitty";
            case "cats":
                return "kitties";
            case "dog":
                return "doggo";
            case "dogs":
                return "doggos";
            case "\u043f\u0440\u0438\u0432\u0435\u0442":
                return "\u043f\u0440\u0438\u0432\u0435\u0442\u0438\u043a";
            case "\u043f\u043e\u043a\u0430":
                return "\u043f\u043e\u043a\u0430-\u043f\u043e\u043a\u0430";
            case "\u0441\u043f\u0430\u0441\u0438\u0431\u043e":
                return "\u0441\u043f\u0430\u0441\u0438\u0431\u043a\u0438";
            case "\u043f\u043e\u0436\u0430\u043b\u0443\u0439\u0441\u0442\u0430":
                return "\u043f\u043e\u0436\u0430\u043b\u0443\u0439\u0441\u0442\u043e\u0447\u043a\u0438";
            case "\u0434\u0430":
                return tier >= 4 ? "\u0434\u0430-\u0434\u0430" : null;
            case "\u043d\u0435\u0442":
                return tier >= 4 ? "\u043d\u0435\u0442\u0443\u0448\u043a\u0438" : null;
            default:
                return null;
        }
    }

    private static boolean distortChance(String lower, int start, int tier) {
        int threshold = tier == 2 ? 35 : tier == 3 ? 60 : tier == 4 ? 80 : 100;
        if (threshold >= 100) {
            return true;
        }
        return hash(lower, start, SALT_DISTORT) % 100 < threshold;
    }

    private static boolean shouldStutter(String lower, String replacement, int start, int tier) {
        if (lower.length() < 4 || replacement.length() < 3) {
            return false;
        }
        if (lower.indexOf('\'') >= 0 || lower.indexOf('\u2019') >= 0) {
            return false;
        }
        if (STUTTER_SKIP.contains(lower)) {
            return false;
        }
        int threshold = tier == 2 ? 12 : tier == 3 ? 25 : tier == 4 ? 40 : 55;
        return hash(lower, start, SALT_STUTTER) % 100 < threshold;
    }

    private static String uwuLetters(String word) {
        StringBuilder result = new StringBuilder(word.length());
        for (int index = 0; index < word.length(); ) {
            int codePoint = word.codePointAt(index);
            int replacement = codePoint;
            if (codePoint == 'r') {
                replacement = 'w';
            } else if (codePoint == 'R') {
                replacement = 'W';
            } else if (codePoint == 'l') {
                replacement = 'w';
            } else if (codePoint == 'L') {
                replacement = 'W';
            }
            result.appendCodePoint(replacement);
            index += Character.charCount(codePoint);
        }
        return result.toString();
    }

    private static String matchCase(String original, String replacement) {
        if (replacement.isEmpty()) {
            return replacement;
        }
        if (isAllUpper(original)) {
            return replacement.toUpperCase(Locale.ROOT);
        }
        int first = original.codePointAt(0);
        if (Character.isUpperCase(first)) {
            int firstReplacement = replacement.codePointAt(0);
            int firstLength = Character.charCount(firstReplacement);
            return replacement.substring(0, firstLength).toUpperCase(Locale.ROOT)
                    + replacement.substring(firstLength);
        }
        return replacement;
    }

    private static boolean isAllUpper(String word) {
        boolean hasLetter = false;
        for (int index = 0; index < word.length(); ) {
            int codePoint = word.codePointAt(index);
            if (Character.isLetter(codePoint)) {
                hasLetter = true;
                if (!Character.isUpperCase(codePoint)) {
                    return false;
                }
            }
            index += Character.charCount(codePoint);
        }
        return hasLetter;
    }

    private static int hash(String value, int offset, int salt) {
        int hash = 0x811C9DC5 ^ salt;
        for (int index = 0; index < value.length(); index++) {
            hash ^= value.charAt(index);
            hash *= 0x01000193;
        }
        hash ^= offset;
        hash *= 0x01000193;
        hash ^= hash >>> 16;
        return hash & 0x7fffffff;
    }

    private static void appendRaw(
            StringBuilder out, int[] boundary, String text, int start, int end) {
        int outStart = out.length();
        out.append(text, start, end);
        for (int index = start; index <= end; index++) {
            boundary[index] = outStart + (index - start);
        }
    }

    private static void appendReplacement(
            StringBuilder out, int[] boundary, int start, int end, String replacement) {
        int outStart = out.length();
        boundary[start] = outStart;
        out.append(replacement);
        int outEnd = out.length();
        for (int index = start + 1; index < end; index++) {
            boundary[index] = outStart;
        }
        boundary[end] = outEnd;
    }

    private static List<MessageEntity> remapEntities(
            List<MessageEntity> entities, int[] boundary, int originalLength, int outputLength) {
        List<MessageEntity> remapped = new ArrayList<>();
        if (entities == null) {
            return remapped;
        }
        for (MessageEntity entity : entities) {
            if (entity == null || entity.offset() < 0 || entity.length() <= 0) {
                continue;
            }
            long endLong = (long) entity.offset() + entity.length();
            if (endLong > originalLength) {
                continue;
            }
            int start = entity.offset();
            int end = (int) endLong;
            int newStart = boundary[start];
            int newEnd = boundary[end];
            int newLength = newEnd - newStart;
            if (newLength <= 0 || newStart < 0 || newEnd > outputLength) {
                continue;
            }
            remapped.add(new MessageEntity(entity.type(), newStart, newLength, entity.url()));
        }
        return remapped;
    }

    static final class Result {

        private final String text;
        private final List<MessageEntity> entities;

        Result(String text, List<MessageEntity> entities) {
            this.text = text;
            this.entities = entities;
        }

        String text() {
            return text;
        }

        List<MessageEntity> entities() {
            return entities;
        }
    }
}
