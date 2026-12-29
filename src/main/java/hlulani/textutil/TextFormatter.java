package hlulani.textutil;

import java.text.BreakIterator;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Utility class providing methods for cleaning and standardizing text strings.
 *
 * <p>
 * Every method that returns a String returns null when it is given null. To run
 * several steps at once, see {@link TextCleaner}.</p>
 *
 * @author Hlulani Ndlovu (HlulaniNdlovu-dev)
 * @version 2.0
 */
public class TextFormatter {

    /** Not needed: every method is static. Kept so that 1.0 code still compiles. */
    public TextFormatter() {
    }

    private static final Pattern LINE_BREAK = Pattern.compile("\r\n|[\n\r\u000B\f\u0085\u2028\u2029]");

    /** Terminal codes: colours and cursor moves, then links and window titles. */
    private static final Pattern ANSI_CODE = Pattern.compile(
            "\u001B\\[[0-?]*[ -/]*[@-~]|\u001B\\][^\u0007\u001B]*(?:\u0007|\u001B\\\\)");

    /**
     * Normalizes the spacing within a string by replacing all sequences of one
     * or more whitespace characters with a single space.
     *
     * <p>
     * Spaces, tabs, line breaks and Unicode spaces (such as the non-breaking
     * space that web pages and Word use) all count as whitespace. It also
     * removes leading and trailing spaces from the final result.</p>
     *
     * @param text The input string that needs whitespace normalization.
     * @return The string with all whitespace compacted to single spaces, or
     * null if the input is null.
     */
    public static String normalizeWhitespace(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder result = new StringBuilder(text.length());
        boolean spacePending = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (isSpace(c)) {
                // Only write the space once we know another word follows.
                spacePending = result.length() > 0;
            } else {
                if (spacePending) {
                    result.append(' ');
                    spacePending = false;
                }
                result.append(c);
            }
        }
        return result.toString();
    }

    /**
     * Normalizes the spacing in a string (replacing all sequences of whitespace
     * with a single space) and then splits the resulting string into an array
     * of words using that single space as the delimiter.
     *
     * <p>
     * This process effectively tokenizes the string by any whitespace (spaces,
     * tabs, newlines) while ignoring extra or consecutive delimiters.</p>
     *
     * @param text The input string to be normalized and split.
     * @return A String array containing the individual words (tokens) from the
     * text. Returns an empty array if the input text is null, empty or blank.
     */
    public static String[] cleanAndSplitToWords(String text) {
        String normalized = normalizeWhitespace(text);
        if (normalized == null || normalized.isEmpty()) {
            return new String[0];
        }
        return normalized.split(" ");
    }

    /**
     * Normalizes the spacing in the input string, then converts the result,
     * including its single spaces, into a character array.
     *
     * <p>
     * Example: {@code "hi \t yo"} becomes {@code {'h', 'i', ' ', 'y', 'o'}}.</p>
     *
     * @param text The input string to be normalized and converted.
     * @return A char array containing every character of the normalized string,
     * including spaces. Returns an empty array if the input is null or blank.
     */
    public static char[] normalizeAndToCharArray(String text) {
        String normalized = normalizeWhitespace(text);
        return normalized == null ? new char[0] : normalized.toCharArray();
    }

    /**
     * Removes every character that is not a letter, a digit, an accent or
     * whitespace, wherever it is in the text.
     *
     * <p>
     * Example: {@code "R100, please!"} becomes {@code "R100 please"}.</p>
     *
     * @param text The input string.
     * @return The text without symbols, or null if the input is null.
     */
    public static String trimSymbols(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder result = new StringBuilder(text.length());
        text.codePoints()
                .filter(c -> isWordCharacter(c) || isSpace(c))
                .forEach(result::appendCodePoint);
        return result.toString();
    }

    /**
     * Repairs garbled characters caused by reading UTF-8 text with the wrong
     * encoding (Windows-1252 or Latin-1).
     *
     * <p>
     * Example: {@code "caf\u00C3\u00A9"} becomes {@code "caf\u00E9"}. Text that
     * was garbled several times over is repaired too. Characters that could be
     * correct are left alone, so some damage may remain.</p>
     *
     * @param text The input string.
     * @return The repaired text, or null if the input is null.
     */
    public static String fixEncoding(String text) {
        return text == null ? null : EncodingFixer.fix(text);
    }

    /**
     * Removes characters that can't be seen but break searches, comparisons and
     * passwords: zero-width spaces, soft hyphens, byte order marks, control
     * characters, text-direction overrides and hidden "tag" characters.
     *
     * <p>
     * Line breaks and tabs stay. So do the joiners that emoji and scripts such
     * as Persian and Hindi need.</p>
     *
     * @param text The input string.
     * @return The text without invisible characters, or null if the input is
     * null.
     */
    public static String removeInvisible(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder result = new StringBuilder(text.length());
        boolean inFlag = false;
        for (int i = 0; i < text.length();) {
            int c = text.codePointAt(i);
            i += Character.charCount(c);

            boolean keep;
            if (c >= 0xE0000 && c <= 0xE007F) {
                // Tags are only real in flags such as Scotland's.
                keep = inFlag;
            } else if (c == 0x200C || c == 0x200D) {
                keep = result.length() > 0 && i < text.length()
                        && needsJoiner(result.codePointBefore(result.length()))
                        && needsJoiner(text.codePointAt(i));
                inFlag = false;
            } else {
                keep = !isInvisible(c);
                inFlag = c == 0x1F3F4;
            }
            if (keep) {
                result.appendCodePoint(c);
            }
        }
        return result.toString();
    }

    /**
     * Removes the colour and formatting codes that programs print to a
     * terminal, which show up as noise in saved logs.
     *
     * @param text The input string.
     * @return The text without terminal codes, or null if the input is null.
     */
    public static String removeAnsiCodes(String text) {
        return text == null ? null : ANSI_CODE.matcher(text).replaceAll("");
    }

    /**
     * Replaces typographic punctuation with the plain keyboard version: curly
     * quotes become straight, long dashes become "-" and the one-character
     * ellipsis becomes three dots.
     *
     * @param text The input string.
     * @return The text with plain punctuation, or null if the input is null.
     */
    public static String straightenPunctuation(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '\u2018': case '\u2019': case '\u201A': case '\u201B': case '\u2032':
                    result.append('\'');
                    break;
                case '\u201C': case '\u201D': case '\u201E': case '\u201F': case '\u2033':
                    result.append('"');
                    break;
                case '\u2010': case '\u2011': case '\u2012': case '\u2013':
                case '\u2014': case '\u2015': case '\u2212':
                    result.append('-');
                    break;
                case '\u2026':
                    result.append("...");
                    break;
                default:
                    result.append(c);
            }
        }
        return result.toString();
    }

    /**
     * Tidies spacing but keeps separate lines: spaces inside each line are
     * reduced to one, line ends are trimmed, all line breaks become
     * {@code \n}, and there is never more than one blank line in a row.
     *
     * @param text The input string.
     * @return The tidied text, or null if the input is null.
     */
    public static String tidyLines(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder result = new StringBuilder(text.length());
        boolean blankPending = false;
        for (String line : LINE_BREAK.split(text)) {
            String tidy = normalizeWhitespace(line);
            if (tidy.isEmpty()) {
                blankPending = true;
                continue;
            }
            if (result.length() > 0) {
                result.append(blankPending ? "\n\n" : "\n");
            }
            result.append(tidy);
            blankPending = false;
        }
        return result.toString();
    }

    /**
     * Replaces accented Latin letters with plain ones, which helps when
     * searching or sorting. Letters of other alphabets are not changed.
     *
     * <p>
     * Example: {@code "S\u00E3o Tom\u00E9"} becomes {@code "Sao Tome"}.</p>
     *
     * @param text The input string.
     * @return The text without accents, or null if the input is null.
     */
    public static String removeAccents(String text) {
        if (text == null) {
            return null;
        }
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        StringBuilder result = new StringBuilder(decomposed.length());
        boolean afterLatin = false;
        for (int i = 0; i < decomposed.length();) {
            int c = decomposed.codePointAt(i);
            i += Character.charCount(c);
            if (Character.getType(c) == Character.NON_SPACING_MARK) {
                if (!afterLatin) {
                    result.appendCodePoint(c);
                }
                continue;
            }
            afterLatin = Character.UnicodeScript.of(c) == Character.UnicodeScript.LATIN;
            String plain = plainLetter(c);
            if (plain == null) {
                result.appendCodePoint(c);
            } else {
                result.append(plain);
            }
        }
        return Normalizer.normalize(result, Normalizer.Form.NFC);
    }

    /**
     * Turns text into a lowercase name for web addresses and files.
     *
     * <p>
     * Example: {@code "Caf\u00E9 & Bar: What's New?"} becomes
     * {@code "cafe-bar-whats-new"}. Letters of other alphabets are kept.</p>
     *
     * @param text The input string.
     * @return The slug, which is empty if the text has no letters or digits, or
     * null if the input is null.
     */
    public static String slugify(String text) {
        if (text == null) {
            return null;
        }
        String plain = removeAccents(straightenPunctuation(removeInvisible(text)));
        StringBuilder result = new StringBuilder(plain.length());
        boolean dashPending = false;
        for (int i = 0; i < plain.length();) {
            int c = plain.codePointAt(i);
            i += Character.charCount(c);
            if (isWordCharacter(c)) {
                if (dashPending && result.length() > 0) {
                    result.append('-');
                }
                dashPending = false;
                result.appendCodePoint(c);
            } else if (c != '\'') {
                dashPending = true;
            }
        }
        return result.toString().toLowerCase(Locale.ROOT);
    }

    /**
     * Shortens text to at most {@code maxLength} characters, ending it with an
     * ellipsis. It cuts between words where it can, and never through an emoji
     * or an accented letter.
     *
     * <p>
     * Example: {@code truncate("The quick brown fox", 12)} gives
     * {@code "The quick\u2026"}.</p>
     *
     * @param text The input string.
     * @param maxLength The longest result allowed, ellipsis included, measured
     * like {@link String#length()}.
     * @return The text, shortened if it was too long, or null if the input is
     * null.
     * @throws IllegalArgumentException if maxLength is negative
     */
    public static String truncate(String text, int maxLength) {
        if (maxLength < 0) {
            throw new IllegalArgumentException("maxLength must not be negative: " + maxLength);
        }
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        if (maxLength == 0) {
            return "";
        }
        int limit = maxLength - 1;
        BreakIterator characters = BreakIterator.getCharacterInstance(Locale.ROOT);
        characters.setText(text);
        int end = characters.isBoundary(limit) ? limit : characters.preceding(limit);

        if (!isSpace(text.charAt(end))) {
            int wordEnd = end;
            while (wordEnd > 0 && !isSpace(text.charAt(wordEnd - 1))) {
                wordEnd--;
            }
            // One very long word: cut it rather than return nothing.
            if (!normalizeWhitespace(text.substring(0, wordEnd)).isEmpty()) {
                end = wordEnd;
            }
        }
        while (end > 0 && isSpace(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end) + '\u2026';
    }

    private static boolean isSpace(int c) {
        // isWhitespace misses non-breaking spaces; isSpaceChar misses tabs.
        return Character.isWhitespace(c) || Character.isSpaceChar(c) || c == 0x85;
    }

    private static boolean isWordCharacter(int c) {
        int type = Character.getType(c);
        return Character.isLetterOrDigit(c)
                || type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK;
    }

    private static boolean isInvisible(int c) {
        return Character.isISOControl(c) && !isSpace(c)
                || c == 0x00AD || c == 0x034F || c == 0x061C || c == 0x180E || c == 0xFEFF
                || c >= 0x200B && c <= 0x200F
                || c >= 0x202A && c <= 0x202E
                || c >= 0x2060 && c <= 0x206F;
    }

    private static boolean needsJoiner(int c) {
        return c > 0x7F && !isInvisible(c) && !isSpace(c)
                && Character.UnicodeScript.of(c) != Character.UnicodeScript.LATIN;
    }

    /** Latin letters that Unicode doesn't treat as "letter plus accent". */
    private static String plainLetter(int c) {
        switch (c) {
            case 0x00DF: return "ss";
            case 0x1E9E: return "SS";
            case 0x00E6: return "ae";
            case 0x00C6: return "AE";
            case 0x0153: return "oe";
            case 0x0152: return "OE";
            case 0x00F8: return "o";
            case 0x00D8: return "O";
            case 0x0142: return "l";
            case 0x0141: return "L";
            case 0x0111: case 0x00F0: return "d";
            case 0x0110: case 0x00D0: return "D";
            case 0x00FE: return "th";
            case 0x00DE: return "Th";
            case 0x0131: return "i";
            default: return null;
        }
    }
}
