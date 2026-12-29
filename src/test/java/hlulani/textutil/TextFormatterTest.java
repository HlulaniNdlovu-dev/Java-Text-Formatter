package hlulani.textutil;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TextFormatterTest {

    // Bugs in version 1.0

    @Test
    void normalizeWhitespaceKeepsTheLastWord() {
        assertEquals("hello big world", TextFormatter.normalizeWhitespace("hello  big \t\n world"));
        assertEquals("hello", TextFormatter.normalizeWhitespace("hello"));
    }

    @Test
    void normalizeWhitespaceAcceptsLeadingSpaces() {
        assertEquals("hi there", TextFormatter.normalizeWhitespace("  hi there  "));
        assertEquals("", TextFormatter.normalizeWhitespace("   "));
        assertEquals("", TextFormatter.normalizeWhitespace(""));
    }

    @Test
    void nullIsHandledAsDocumented() {
        assertNull(TextFormatter.normalizeWhitespace(null));
        assertArrayEquals(new String[0], TextFormatter.cleanAndSplitToWords(null));
        assertArrayEquals(new char[0], TextFormatter.normalizeAndToCharArray(null));
        assertNull(TextFormatter.trimSymbols(null));
        assertNull(TextFormatter.fixEncoding(null));
        assertNull(TextFormatter.removeInvisible(null));
        assertNull(TextFormatter.removeAnsiCodes(null));
        assertNull(TextFormatter.straightenPunctuation(null));
        assertNull(TextFormatter.tidyLines(null));
        assertNull(TextFormatter.removeAccents(null));
        assertNull(TextFormatter.slugify(null));
        assertNull(TextFormatter.truncate(null, 5));
    }

    @Test
    void emptyTextHasNoWordsOrCharacters() {
        assertArrayEquals(new String[0], TextFormatter.cleanAndSplitToWords(""));
        assertArrayEquals(new String[0], TextFormatter.cleanAndSplitToWords("  \n "));
        assertArrayEquals(new char[0], TextFormatter.normalizeAndToCharArray(""));
    }

    // The original features

    @Test
    void nonBreakingSpacesCountAsSpaces() {
        assertEquals("R 100", TextFormatter.normalizeWhitespace("R\u00A0100\u2003"));
    }

    @Test
    void splitsWordsAndCharacters() {
        assertArrayEquals(new String[]{"a", "bc", "d"}, TextFormatter.cleanAndSplitToWords(" a  bc\td "));
        assertArrayEquals("hi yo".toCharArray(), TextFormatter.normalizeAndToCharArray("hi \t yo"));
    }

    @Test
    void trimSymbolsKeepsLettersDigitsAndSpaces() {
        assertEquals("R100 please", TextFormatter.trimSymbols("R100, please!"));
        assertEquals("हिन्दी", TextFormatter.trimSymbols("हिन्दी!"));
        assertEquals("ok ", TextFormatter.trimSymbols("ok 😀"));
    }

    // New features

    @Test
    void removesInvisibleCharacters() {
        assertEquals("password", TextFormatter.removeInvisible("\uFEFFpass\u200Bwo\u00ADrd\u0000"));
        assertEquals("abc", TextFormatter.removeInvisible("a\u202Eb\u2066c"));
        assertEquals("a\tb\n", TextFormatter.removeInvisible("a\tb\n"));
        assertEquals("ab", TextFormatter.removeInvisible("a\u200Db"));
        assertEquals("hi", TextFormatter.removeInvisible("hi" + tag('x') + tag('y')));
    }

    @Test
    void keepsJoinersThatMatter() {
        String family = "👨\u200D👩\u200D👧";
        String persian = "می\u200Cخواهم";
        String scotland = "🏴" + tag('g') + tag('b') + tag('s') + tag('c') + tag('t') + tag('\u007F');
        assertEquals(family, TextFormatter.removeInvisible(family));
        assertEquals("❤\uFE0F\u200D🔥", TextFormatter.removeInvisible("❤\uFE0F\u200D🔥"));
        assertEquals(persian, TextFormatter.removeInvisible(persian));
        assertEquals(scotland, TextFormatter.removeInvisible(scotland));
    }

    @Test
    void removesTerminalCodes() {
        assertEquals("ERROR: failed", TextFormatter.removeAnsiCodes("\u001B[1;31mERROR\u001B[0m: failed"));
        assertEquals("link", TextFormatter.removeAnsiCodes("\u001B]8;;https://a.b\u0007link\u001B]8;;\u001B\\"));
        assertEquals("array[0m]", TextFormatter.removeAnsiCodes("array[0m]"));
    }

    @Test
    void straightensPunctuation() {
        assertEquals("\"It's\" 1-2 - so...", TextFormatter.straightenPunctuation("“It’s” 1–2 — so…"));
    }

    @Test
    void tidiesLinesButKeepsThem() {
        assertEquals("one two\nthree\n\nfour",
                TextFormatter.tidyLines("\r\n one   two \r\nthree\r\r\n\n\n four\t\n\n"));
        assertEquals("", TextFormatter.tidyLines(" \n "));
    }

    @Test
    void removesLatinAccentsOnly() {
        assertEquals("Sao Tome, Lodz, Strasse", TextFormatter.removeAccents("São Tomé, Łódź, Straße"));
        assertEquals("йод हिन्दी", TextFormatter.removeAccents("йод हिन्दी"));
    }

    @Test
    void makesSlugs() {
        assertEquals("cafe-bar-whats-new", TextFormatter.slugify(" Café & Bar: What’s New? "));
        assertEquals("привет-мир", TextFormatter.slugify("Привет, мир!"));
        assertEquals("", TextFormatter.slugify("!!!"));
    }

    @Test
    void truncatesBetweenWords() {
        assertEquals("The quick…", TextFormatter.truncate("The quick brown fox", 12));
        assertEquals("The quick…", TextFormatter.truncate("The quick brown fox", 10));
        assertEquals("The…", TextFormatter.truncate("The quick brown fox", 9));
        assertEquals("short", TextFormatter.truncate("short", 5));
        assertEquals("ext…", TextFormatter.truncate("extraordinary", 4));
        assertEquals("…", TextFormatter.truncate("extraordinary", 1));
        assertEquals("", TextFormatter.truncate("extraordinary", 0));
        assertThrows(IllegalArgumentException.class, () -> TextFormatter.truncate("a", -1));
    }

    @Test
    void truncateNeverSplitsACharacter() {
        assertEquals("a…", TextFormatter.truncate("a😀😀😀", 3));
        assertEquals("a…", TextFormatter.truncate("ae\u0301bcd", 3));
        String text = "  I 😀 naïve cafe\u0301s, 日本語 too 👍🏽 ";
        for (int max = 0; max <= text.length(); max++) {
            String cut = TextFormatter.truncate(text, max);
            assertEquals(true, cut.length() <= max, "too long at " + max);
        }
    }

    private static String tag(char c) {
        return new String(Character.toChars(0xE0000 + c));
    }
}
