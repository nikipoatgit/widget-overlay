package com.nikipo.widgetoverlay.telemetry.parser;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Reads the rows of a CSV file, whatever separator and character set it uses. */
final class CsvReader implements AutoCloseable {

    private static final char BYTE_ORDER_MARK = '\uFEFF';
    /** What programs write for a value that they do not have, such as pandas, databases and Excel. */
    private static final Set<String> MISSING = Set.of("", "nan", "null", "none", "n/a", "#n/a", "-", "inf", "-inf");

    private final char separator;
    private final CSVParser parser;
    private final Iterator<CSVRecord> records;
    private final List<String> header;
    private final List<String> columns = new ArrayList<>();
    private CSVRecord row;
    private int rowNumber;

    CsvReader(Path file) throws IOException, ParserException {
        // Latin-1 can read any bytes, so the first line can be examined before the character set is known.
        String firstLine = readFirstLine(file);
        if (firstLine.indexOf('\0') >= 0) {
            throw new ParserException("This is not a CSV file, or it is saved as UTF-16: " + file.getFileName()
                    + ". Save it as CSV with UTF-8.");
        }
        separator = findSeparator(firstLine);
        CSVFormat format = CSVFormat.DEFAULT.builder().setDelimiter(separator).setTrim(true).get();
        parser = CSVParser.parse(open(file, findCharset(firstLine)), format);
        try {
            records = parser.iterator();
            if (!next()) {
                throw new ParserException("The file is empty: " + file.getFileName());
            }
            header = row.toList();
            nameColumns();
        } catch (ParserException | RuntimeException e) {
            parser.close();
            throw e;
        }
    }

    private static String readFirstLine(Path file) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.ISO_8859_1)) {
            String line = reader.readLine();
            while (line != null && line.isBlank()) {
                line = reader.readLine();
            }
            return line == null ? "" : line;
        }
    }

    /** The separator found most often outside of quotes. */
    private static char findSeparator(String line) {
        String unquoted = line.replaceAll("\"[^\"]*\"", "");
        char best = ',';
        for (char candidate : new char[]{';', '\t'}) {
            if (count(unquoted, candidate) > count(unquoted, best)) {
                best = candidate;
            }
        }
        return best;
    }

    private static long count(String text, char character) {
        return text.chars().filter(c -> c == character).count();
    }

    private static Charset findCharset(String line) {
        try {
            StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(line.getBytes(StandardCharsets.ISO_8859_1)));
            return StandardCharsets.UTF_8;
        } catch (CharacterCodingException e) {
            return StandardCharsets.ISO_8859_1;
        }
    }

    /** Unlike the readers of {@link Files}, this one replaces bytes that it cannot read. */
    private static BufferedReader open(Path file, Charset charset) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(Files.newInputStream(file), charset));
        reader.mark(1);
        if (reader.read() != BYTE_ORDER_MARK) {
            reader.reset();
        }
        return reader;
    }

    private void nameColumns() {
        Set<String> used = new HashSet<>();
        for (int i = 0; i < header.size(); i++) {
            String name = header.get(i).isBlank() ? "Column " + (i + 1) : header.get(i);
            String unique = name;
            for (int n = 2; !used.add(unique); n++) {
                unique = name + " (" + n + ")";
            }
            columns.add(unique);
        }
    }

    /** The first row as it is in the file. */
    List<String> header() {
        return header;
    }

    /** A different, readable name for each column. */
    List<String> columns() {
        return columns;
    }

    /** Whether numbers can be written as 1,5. */
    boolean hasDecimalComma() {
        return separator != ',';
    }

    /** Goes to the next row that is not empty. */
    boolean next() throws ParserException {
        try {
            if (!records.hasNext()) {
                return false;
            }
            row = records.next();
            rowNumber++;
            return true;
        } catch (UncheckedIOException | IllegalStateException e) {
            throw new ParserException("The file cannot be read after row " + rowNumber
                    + ". Check the quotation marks there.", e);
        }
    }

    /** Number of the current row. The header is row 1, and empty lines do not count. */
    int rowNumber() {
        return rowNumber;
    }

    /** Null if the value is missing. Rows can be shorter than the header. */
    String value(int column) {
        String text = column < row.size() ? row.get(column) : "";
        return MISSING.contains(text.toLowerCase(Locale.ROOT)) ? null : text;
    }

    @Override
    public void close() throws IOException {
        parser.close();
    }
}
