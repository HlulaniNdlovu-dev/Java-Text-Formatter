package hlulani.textutil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class TextCleanerTest {

    @Test
    void standardRepairsAndTidiesButKeepsStyle() {
        String messy = "\uFEFF  \u001B[32mThe cafÃ©\u001B[0m   is\u200B “open” \r\n\r\n\r\n Itâ€™s\u00A0nice ";
        String clean = "The café is “open”\n\nIt’s nice";
        assertEquals(clean, TextCleaner.standard().clean(messy));
        assertEquals(clean, TextCleaner.standard().clean(clean));
        assertNull(TextCleaner.standard().clean(null));
    }

    @Test
    void customCleanerRunsOnlyTheChosenSteps() {
        TextCleaner cleaner = TextCleaner.builder()
                .straightenPunctuation(true)
                .removeAccents(true)
                .singleLine(true)
                .build();
        assertEquals("\"cafe\" now", cleaner.clean("“café”\n  now"));
        assertEquals("  a  ", TextCleaner.builder().build().clean("  a  "));
    }

    @Test
    void accentsEndUpStoredOneWay() {
        assertEquals("caf\u00E9", TextCleaner.standard().clean("cafe\u0301"));
    }

    @Test
    void garbledByteOrderMarkIsRemoved() {
        assertEquals("id,name", TextCleaner.standard().clean("ï»¿id,name"));
    }
}
