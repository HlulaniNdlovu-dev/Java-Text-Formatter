package hlulani.textutil;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FixEncodingTest {

    /** Bytes 0x80 to 0x9F in Windows-1252; unused bytes keep their own value. */
    private static final String CP1252
            = "€\u0081‚ƒ„…†‡ˆ‰Š‹Œ\u008DŽ\u008F\u0090‘’“”•–—˜™š›œ\u009DžŸ";

    @ParameterizedTest
    @ValueSource(strings = {
        "café", "It’s “fine” — really…", "£5 and 20°C", "naïve façade à Paris", "CAFÉ", "Wé", "HÔTEL",
        "São Tomé", "Ångström", "Žižek kaže: šta", "Łódź, dziękuję", "Příliš žluťoučký kůň",
        "Привет, мир", "Мир и война", "Καλημέρα κόσμε", "שלום עולם", "مرحبا بالعالم",
        "नमस्ते दुनिया", "Kuɗin ƙasar", "Eʋegbe ƒe Dɔla", "Sfânta și", "ʻEulo", "日本語のテキスト", "你好，世界", "안녕하세요", "Tiếng Việt", "ok 😀 👍🏽 ✔"
    })
    void repairsGarbledText(String original) {
        String once = garble(original);
        assertEquals(original, TextFormatter.fixEncoding(once));
        assertEquals(original, TextFormatter.fixEncoding(garble(once)));
        assertEquals(original, TextFormatter.fixEncoding(garbleLatin1(original)));
    }

    /** Correct text that happens to look like garbled text. */
    @ParameterizedTest
    @ValueSource(strings = {
        "", "plain text", "café", "«\u00A0CAFÉ\u00A0»", "CAFÉ…", "CAFÉ’S", "voilà…", "“Spaß”", "“olé”—",
        "MAÇÃ…", "“MAÇÃ”", "MANHÃ\u00A0", "20 Å²", "«SMÅ»", "ACME®", "AÇÃO", "São Paulo", "Ångström",
        "“AMANHÔ", "KÖLNKIELÂ’s", "“sofá”—la", "CAFÉ—le", "Привет…", "日本語", "É™", "ÜBER™", "l’été…", "«\u00A0Olé\u00A0»", "100 €", "naïve”…"
    })
    void leavesCorrectTextAlone(String text) {
        assertEquals(text, TextFormatter.fixEncoding(text));
    }

    @Test
    void repairsOnlyTheDamagedPart() {
        assertEquals("日本 café “ok”", TextFormatter.fixEncoding("日本 cafÃ© “ok”"));
    }

    private static String garble(String text) {
        StringBuilder result = new StringBuilder();
        for (char c : garbleLatin1(text).toCharArray()) {
            result.append(c >= 0x80 && c <= 0x9F ? CP1252.charAt(c - 0x80) : c);
        }
        return result.toString();
    }

    private static String garbleLatin1(String text) {
        return new String(text.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);
    }
}
