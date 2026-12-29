package hlulani.textutil;

import java.util.Arrays;

/**
 * Repairs "mojibake": UTF-8 text that some program read as Windows-1252 or
 * Latin-1, turning one character into two, three or four wrong ones.
 *
 * <p>
 * How it works: each garbled character is turned back into the byte it came
 * from. If a group of those bytes is a valid UTF-8 character, the group is
 * replaced by that character. Some correct text looks like garbled text by
 * chance (for example a capital E-acute followed by an ellipsis), so
 * suspicious groups are only replaced when the characters around them agree.
 * When in doubt, the text is left alone.</p>
 */
final class EncodingFixer {

    /** Text can be garbled more than once, so the repair is repeated. */
    private static final int MAX_LAYERS = 5;

    /** The characters Windows-1252 uses for bytes 0x80 to 0x9F (0 = unused). */
    private static final char[] CP1252 = {
        '\u20AC', 0, '\u201A', '\u0192', '\u201E', '\u2026', '\u2020', '\u2021',
        '\u02C6', '\u2030', '\u0160', '\u2039', '\u0152', 0, '\u017D', 0,
        0, '\u2018', '\u2019', '\u201C', '\u201D', '\u2022', '\u2013', '\u2014',
        '\u02DC', '\u2122', '\u0161', '\u203A', '\u0153', 0, '\u017E', '\u0178'
    };

    /**
     * Characters that often follow a letter in correct text: spaces, quotes,
     * dashes, trademark signs and superscripts.
     */
    private static final String COMMON_AFTER_A_LETTER
            = "\u00A0\u00A9\u00AA\u00AB\u00AE\u00B0\u00B2\u00B3\u00B7\u00B9\u00BA\u00BB"
            + "\u2013\u2014\u2018\u2019\u201C\u201D\u2022\u2026\u2039\u203A\u2122";

    private EncodingFixer() {
    }

    static String fix(String text) {
        String current = text;
        for (int i = 0; i < MAX_LAYERS; i++) {
            String next = fixOneLayer(current);
            if (next.equals(current)) {
                break;
            }
            current = next;
        }
        return current;
    }

    private static String fixOneLayer(String text) {
        int length = text.length();
        int[] bytes = new int[length];
        boolean suspicious = false;
        for (int i = 0; i < length; i++) {
            bytes[i] = toByte(text.charAt(i));
            suspicious |= bytes[i] >= 0xC2;
        }
        if (!suspicious) {
            return text;
        }

        // Two or more groups in a row are strong evidence, and so is one long
        // group of odd characters. Remember which first bytes appear in them,
        // so that doubtful groups in the same garbled text are repaired as well.
        boolean[] inRun = new boolean[length];
        boolean[] trustedFirstByte = new boolean[256];
        int i = 0;
        while (i < length) {
            int size = groupSize(bytes, i);
            if (size == 0) {
                i++;
                continue;
            }
            int start = i;
            int groups = 0;
            while (size > 0) {
                groups++;
                i += size;
                size = groupSize(bytes, i);
            }
            boolean clear = groups == 1 && bytes[start] >= 0xE0 && !isCommon(text, start + 1, i);
            if (groups > 1 || clear) {
                Arrays.fill(inRun, start, i, true);
                for (int j = start; j < i; j++) {
                    if (bytes[j] >= 0xC2) {
                        trustedFirstByte[bytes[j]] = true;
                    }
                }
            }
        }

        StringBuilder result = new StringBuilder(length);
        i = 0;
        while (i < length) {
            int size = groupSize(bytes, i);
            if (size > 0 && (inRun[i] || isConvincing(result, text, bytes, i, size, trustedFirstByte))) {
                result.appendCodePoint(decode(bytes, i, size));
                i += size;
            } else {
                result.append(text.charAt(i));
                i++;
            }
        }
        return result.toString();
    }

    /**
     * Decides whether a group that stands on its own is really garbled.
     *
     * @param repaired the text before the group, already repaired
     */
    private static boolean isConvincing(CharSequence repaired, String text, int[] bytes, int start,
            int size, boolean[] trustedFirstByte) {
        int first = bytes[start];
        int codePoint = decode(bytes, start, size);
        if (first > 0xC3 && trustedFirstByte[first]) {
            return true;
        }
        if (size > 2) {
            // The garbled byte order mark is made of "common" characters.
            return size == 4 || codePoint == 0xFEFF;
        }

        char before = charBefore(repaired, 1);
        char after = start + size < text.length() ? text.charAt(start + size) : ' ';
        if (first <= 0xC3) {
            // Western European letters and symbols: by far the usual case.
            // E-acute is so frequent that it is always repaired.
            return codePoint == 0xE9 || !Character.isISOControl(codePoint)
                    && (!isCommon(text, start + 1, start + size)
                    || !Character.isUpperCase(before)
                    || Character.isLetterOrDigit(after));
        }
        // Other alphabets with Latin letters. A capital straight after a small
        // letter is wrong in itself. Otherwise the group must start a word,
        // or follow its first letter; "20 A-ring squared" must survive.
        // (0xDF is the German sharp s, the one small letter among them.)
        if (Character.isLowerCase(before) && first != 0xDF) {
            return true;
        }
        boolean nearWordStart = !Character.isLetter(before)
                || !Character.isLetter(charBefore(repaired, 2));
        return nearWordStart && Character.isLetter(after);
    }

    private static char charBefore(CharSequence text, int distance) {
        return text.length() >= distance ? text.charAt(text.length() - distance) : ' ';
    }

    private static boolean isCommon(String text, int start, int end) {
        for (int i = start; i < end; i++) {
            if (COMMON_AFTER_A_LETTER.indexOf(text.charAt(i)) < 0) {
                return false;
            }
        }
        return true;
    }

    /** Length of the valid UTF-8 group starting here, or 0 if there is none. */
    private static int groupSize(int[] bytes, int start) {
        if (start >= bytes.length) {
            return 0;
        }
        int first = bytes[start];
        int size;
        if (first >= 0xC2 && first <= 0xDF) {
            size = 2;
        } else if (first >= 0xE0 && first <= 0xEF) {
            size = 3;
        } else if (first >= 0xF0 && first <= 0xF4) {
            size = 4;
        } else {
            return 0;
        }
        if (start + size > bytes.length) {
            return 0;
        }
        for (int i = start + 1; i < start + size; i++) {
            if (bytes[i] < 0x80 || bytes[i] > 0xBF) {
                return 0;
            }
        }
        int codePoint = decode(bytes, start, size);
        boolean tooLong = size == 3 && codePoint < 0x800 || size == 4 && codePoint < 0x10000;
        boolean surrogate = codePoint >= 0xD800 && codePoint <= 0xDFFF;
        if (tooLong || surrogate || codePoint > Character.MAX_CODE_POINT) {
            return 0;
        }
        // Emoji newer than the running Java version are not "defined" to it.
        return size == 4 || Character.isDefined(codePoint) ? size : 0;
    }

    private static int decode(int[] bytes, int start, int size) {
        int codePoint = bytes[start] & (0xFF >> (size + 1));
        for (int i = start + 1; i < start + size; i++) {
            codePoint = codePoint << 6 | bytes[i] & 0x3F;
        }
        return codePoint;
    }

    /** The byte a character came from, or -1 if it can't have been one. */
    private static int toByte(char c) {
        if (c <= 0xFF) {
            return c;
        }
        for (int i = 0; i < CP1252.length; i++) {
            if (CP1252[i] == c) {
                return 0x80 + i;
            }
        }
        return -1;
    }
}
