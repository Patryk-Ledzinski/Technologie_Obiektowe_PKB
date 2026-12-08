package pl.edu.agh.pkb.csv;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvCodecTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldWriteAndReadQuotedAndEscapedFields() {
        Path file = tempDir.resolve("test.csv");
        List<String> header = List.of("id", "name", "note");
        List<List<String>> rows = List.of(
                List.of("1", "Jan, \"Kuba\"", "Line 1\nLine 2")
        );

        CsvCodec.writeCsv(file, header, rows);
        List<List<String>> loaded = CsvCodec.readCsv(file, header);

        assertEquals(1, loaded.size());
        assertEquals("1", loaded.get(0).get(0));
        assertEquals("Jan, \"Kuba\"", loaded.get(0).get(1));
        assertEquals("Line 1\nLine 2", loaded.get(0).get(2));
    }

    @Test
    void shouldThrowOnInvalidHeader() throws Exception {
        Path file = tempDir.resolve("bad.csv");
        java.nio.file.Files.writeString(file, "wrong,header\n1,2\n");

        assertThrows(CsvException.class, () -> CsvCodec.readCsv(file, List.of("id", "name")));
    }
}