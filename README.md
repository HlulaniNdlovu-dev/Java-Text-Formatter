# Java Text Formatter

Cleans messy text in Java. It repairs garbled characters, removes invisible ones and tidies spacing. It needs Java 8 or newer and has no dependencies.

```java
import hlulani.textutil.TextCleaner;

TextCleaner.standard().clean("The cafÃ©   isnâ€™t open ");
// "The café isn’t open"
```

Use it on text from CSV files, web pages, PDFs, logs, forms or anything people paste in.

## Install

It isn't on Maven Central yet. Build it yourself with Maven:

```bash
git clone https://github.com/HlulaniNdlovu-dev/Java-Text-Formatter.git
cd Java-Text-Formatter
mvn install
```

Then add it to your project:

```xml
<dependency>
  <groupId>io.github.hlulanindlovu-dev</groupId>
  <artifactId>java-text-formatter</artifactId>
  <version>2.0.0-SNAPSHOT</version>
</dependency>
```

## Clean everything at once

`TextCleaner.standard()` repairs garbled characters, removes terminal codes and invisible characters, and tidies spaces. It keeps your line breaks, accents and curly quotes.

Build your own to choose the steps:

```java
TextCleaner forSearch = TextCleaner.builder()
        .fixEncoding(true)
        .removeInvisible(true)
        .straightenPunctuation(true)
        .removeAccents(true)
        .singleLine(true)
        .build();

forSearch.clean("“São\u00A0Tomé”\n");   // "\"Sao Tome\""
```

A cleaner never changes once built, so you can share one between threads.

## Or use one method

All of these are static methods of `TextFormatter`.

| Method | Before | After |
| --- | --- | --- |
| `fixEncoding` | `cafÃ©` | `café` |
| `removeInvisible` | `pass` + zero-width space + `word` | `password` |
| `removeAnsiCodes` | `\u001B[31mERROR\u001B[0m` | `ERROR` |
| `straightenPunctuation` | `“It’s” 1–2…` | `"It's" 1-2...` |
| `removeAccents` | `São Tomé` | `Sao Tome` |
| `normalizeWhitespace` | `a  b\n c` | `a b c` |
| `tidyLines` | `a  b \r\n c` | `a b\nc` |
| `trimSymbols` | `R100, please!` | `R100 please` |
| `slugify` | `Café & Bar: What’s New?` | `cafe-bar-whats-new` |
| `truncate(text, 12)` | `The quick brown fox` | `The quick…` |
| `cleanAndSplitToWords` | ` a  bc ` | `{"a", "bc"}` |
| `normalizeAndToCharArray` | `hi \t yo` | `{'h', 'i', ' ', 'y', 'o'}` |

Methods that return a `String` return `null` when given `null`.

## Limits of `fixEncoding`

- It repairs UTF-8 text that was read as Windows-1252 or Latin-1, which is the usual cause. Other mix-ups are left alone.
- It guesses from context. When a sequence could be correct text, it usually leaves it, so a few garbled letters can remain. In rare cases it changes correct text.
- It can't bring back characters that were already lost, such as those replaced by `?` or `�`.
- Don't run it on text that shows garbled characters on purpose, like this README.

`removeInvisible` also removes left-to-right and right-to-left marks. Skip it if your Arabic or Hebrew text relies on them.

## Changes in 2.0

- `normalizeWhitespace` no longer drops the last word, and no longer crashes on text that starts with a space.
- `null` and empty text are handled as documented.
- Non-breaking spaces now count as spaces.
- `trimSymbols` now keeps accents and vowel signs, so Hindi and similar scripts stay intact.
- Everything else in the table is new, and so is `TextCleaner`.

## Contributing

Run the tests with `mvn verify`. If `fixEncoding` gets something wrong, open an issue with the text before and the text you expected.

## License

[MIT](LICENSE)
