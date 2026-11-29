package com.phungvanlong.trektoeic.ai.ingestion;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class DocumentParser {
    public static final int MAX_BYTES = 10 * 1024 * 1024;
    private static final int MAX_TEXT = 250_000;

    public record Passage(Integer page, String text) {}

    static List<Passage> read(String name, byte[] bytes) {
        if (bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected a nonempty file up to 10 MiB");
        }
        String filename = name.toLowerCase(Locale.ROOT);
        List<Passage> pages = new ArrayList<>();
        try {
            if (filename.endsWith(".pdf")) {
                try (var pdf = Loader.loadPDF(bytes)) {
                    if (pdf.getNumberOfPages() > 200) throw unsupported();
                    var stripper = new PDFTextStripper();
                    int length = 0;
                    for (int page = 1; page <= pdf.getNumberOfPages(); page++) {
                        stripper.setStartPage(page);
                        stripper.setEndPage(page);
                        String text = normalize(stripper.getText(pdf));
                        length += text.length();
                        if (length > MAX_TEXT) throw unsupported();
                        if (!text.isBlank()) pages.add(new Passage(page, text));
                    }
                }
            } else if (filename.endsWith(".md") || filename.endsWith(".txt")) {
                String text = normalize(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString());
                if (text.length() > MAX_TEXT || text.indexOf(0) >= 0) throw unsupported();
                if (!text.isBlank()) pages.add(new Passage(null, text));
            } else {
                throw unsupported();
            }
        } catch (IOException ex) {
            throw unsupported();
        }
        if (pages.isEmpty()) throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Document has no readable text");
        return pages;
    }

    private static String normalize(String text) {
        return text.replace("\uFEFF", "").replace("\r\n", "\n").strip();
    }

    private static ResponseStatusException unsupported() {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                "Expected a readable PDF, Markdown or UTF-8 text document within extraction limits");
    }

}
