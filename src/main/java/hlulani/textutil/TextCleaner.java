package hlulani.textutil;

import java.text.Normalizer;

/**
 * Runs several cleaning steps in one go. Steps always run in the order that
 * works best, whatever order you switch them on in.
 *
 * <pre>{@code
 * String tidy = TextCleaner.standard().clean(messy);
 *
 * TextCleaner cleaner = TextCleaner.builder()
 *         .fixEncoding(true)
 *         .straightenPunctuation(true)
 *         .build();
 * }</pre>
 *
 * <p>
 * A cleaner never changes after it is built, so one can be shared between
 * threads.</p>
 */
public final class TextCleaner {

    private static final TextCleaner STANDARD = builder()
            .fixEncoding(true)
            .removeAnsiCodes(true)
            .removeInvisible(true)
            .tidyLines(true)
            .build();

    private final boolean fixEncoding;
    private final boolean removeAnsiCodes;
    private final boolean removeInvisible;
    private final boolean straightenPunctuation;
    private final boolean removeAccents;
    private final boolean tidyLines;
    private final boolean singleLine;

    private TextCleaner(Builder builder) {
        fixEncoding = builder.fixEncoding;
        removeAnsiCodes = builder.removeAnsiCodes;
        removeInvisible = builder.removeInvisible;
        straightenPunctuation = builder.straightenPunctuation;
        removeAccents = builder.removeAccents;
        tidyLines = builder.tidyLines;
        singleLine = builder.singleLine;
    }

    /**
     * A sensible default: repairs garbled characters, removes terminal colour
     * codes and invisible characters, and tidies spaces while keeping lines.
     * Curly quotes, dashes and accents are kept.
     *
     * @return the shared standard cleaner
     */
    public static TextCleaner standard() {
        return STANDARD;
    }

    /**
     * Starts a custom cleaner with every step switched off.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Cleans the text. The result is in Unicode NFC form, so an accented letter
     * is stored the same way however it was typed.
     *
     * @param text the text to clean
     * @return the cleaned text, or null if the input is null
     */
    public String clean(String text) {
        if (text == null) {
            return null;
        }
        String result = text;
        if (removeAnsiCodes) {
            result = TextFormatter.removeAnsiCodes(result);
        }
        if (fixEncoding) {
            result = TextFormatter.fixEncoding(result);
        }
        if (removeInvisible) {
            result = TextFormatter.removeInvisible(result);
        }
        if (straightenPunctuation) {
            result = TextFormatter.straightenPunctuation(result);
        }
        if (removeAccents) {
            result = TextFormatter.removeAccents(result);
        }
        if (singleLine) {
            result = TextFormatter.normalizeWhitespace(result);
        } else if (tidyLines) {
            result = TextFormatter.tidyLines(result);
        }
        return Normalizer.normalize(result, Normalizer.Form.NFC);
    }

    /** Chooses the steps of a {@link TextCleaner}. */
    public static final class Builder {

        private boolean fixEncoding;
        private boolean removeAnsiCodes;
        private boolean removeInvisible;
        private boolean straightenPunctuation;
        private boolean removeAccents;
        private boolean tidyLines;
        private boolean singleLine;

        private Builder() {
        }

        /**
         * Switches {@code fixEncoding} on or off.
         *
         * @param on whether to run {@link TextFormatter#fixEncoding}
         * @return this builder
         */
        public Builder fixEncoding(boolean on) {
            fixEncoding = on;
            return this;
        }

        /**
         * Switches {@code removeAnsiCodes} on or off.
         *
         * @param on whether to run {@link TextFormatter#removeAnsiCodes}
         * @return this builder
         */
        public Builder removeAnsiCodes(boolean on) {
            removeAnsiCodes = on;
            return this;
        }

        /**
         * Switches {@code removeInvisible} on or off.
         *
         * @param on whether to run {@link TextFormatter#removeInvisible}
         * @return this builder
         */
        public Builder removeInvisible(boolean on) {
            removeInvisible = on;
            return this;
        }

        /**
         * Switches {@code straightenPunctuation} on or off.
         *
         * @param on whether to run {@link TextFormatter#straightenPunctuation}
         * @return this builder
         */
        public Builder straightenPunctuation(boolean on) {
            straightenPunctuation = on;
            return this;
        }

        /**
         * Switches {@code removeAccents} on or off.
         *
         * @param on whether to run {@link TextFormatter#removeAccents}
         * @return this builder
         */
        public Builder removeAccents(boolean on) {
            removeAccents = on;
            return this;
        }

        /**
         * Switches {@code tidyLines} on or off.
         *
         * @param on whether to run {@link TextFormatter#tidyLines}
         * @return this builder
         */
        public Builder tidyLines(boolean on) {
            tidyLines = on;
            return this;
        }

        /**
         * Switches {@code normalizeWhitespace} on or off.
         *
         * @param on whether to run {@link TextFormatter#normalizeWhitespace},
         * which joins all lines into one; it wins over {@link #tidyLines}
         * @return this builder
         */
        public Builder singleLine(boolean on) {
            singleLine = on;
            return this;
        }

        /**
         * Builds the cleaner.
         *
         * @return a cleaner with the chosen steps
         */
        public TextCleaner build() {
            return new TextCleaner(this);
        }
    }
}
