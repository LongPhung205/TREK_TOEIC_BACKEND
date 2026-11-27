package com.phungvanlong.trektoeic.ai.ingestion;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipInputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;

final class ToeicWordChunker {
    private static final String WORD = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final Pattern QUESTION = Pattern.compile("^Câu\\s+(\\d+)\\s*:");
    private static final int MAX_XML = 4 * 1024 * 1024;
    private static final int MAX_CHUNK = 12_000;

    private ToeicWordChunker() {}

    static List<DocumentParser.Passage> read(byte[] file) {
        if (file.length == 0 || file.length > DocumentParser.MAX_BYTES) throw invalid();
        try (var zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            int remaining = 16 * 1024 * 1024;
            for (int i = 0; i < 512; i++) {
                var entry = zip.getNextEntry();
                if (entry == null) break;
                // Bound decompression even for entries we do not use.
                int limit = Math.min(MAX_XML, remaining);
                byte[] data = zip.readNBytes(limit + 1);
                if (data.length > limit) throw invalid();
                remaining -= data.length;
                if ("word/document.xml".equals(entry.getName())) return parse(data);
            }
        } catch (IOException | ParserConfigurationException | SAXException ex) {
            throw invalid();
        }
        throw invalid();
    }

    private static List<DocumentParser.Passage> parse(byte[] xml)
            throws ParserConfigurationException, IOException, SAXException {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var pages = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml))
                .getElementsByTagNameNS(WORD, "p");
        List<DocumentParser.Passage> result = new ArrayList<>();
        String part = "";
        String group = "";
        var groupContext = new StringBuilder();
        var questionBlock = new StringBuilder();
        boolean hasQuestion = false;
        for (int i = 0; i < pages.getLength(); i++) {
            var paragraph = (Element) pages.item(i);
            var runs = paragraph.getElementsByTagNameNS(WORD, "t");
            var content = new StringBuilder();
            for (int j = 0; j < runs.getLength(); j++) content.append(runs.item(j).getTextContent());
            String line = content.toString().strip();
            if (line.isEmpty()) continue;
            var styles = paragraph.getElementsByTagNameNS(WORD, "pStyle");
            String style = styles.getLength() == 0 ? "" : ((Element) styles.item(0)).getAttributeNS(WORD, "val");
            if ("Heading2".equalsIgnoreCase(style) || "Heading3".equalsIgnoreCase(style)
                    || "--- CHUNK_END ---".equals(line)) {
                flush(result, part, group, groupContext, questionBlock, hasQuestion);
                groupContext.setLength(0);
                questionBlock.setLength(0);
                hasQuestion = false;
                if ("Heading2".equalsIgnoreCase(style)) {
                    part = line;
                    group = "";
                } else if ("Heading3".equalsIgnoreCase(style)) {
                    group = line;
                } else {
                    group = "";
                }
                continue;
            }
            boolean question = QUESTION.matcher(line).find();
            if (hasQuestion && (question || line.startsWith("[METADATA]"))) {
                flush(result, part, group, groupContext, questionBlock, true);
                questionBlock.setLength(0);
                hasQuestion = false;
            }
            if (line.startsWith("[METADATA]")) {
                result.add(new DocumentParser.Passage(null, (part + "\n" + group + "\n" + line).strip()));
                continue;
            }
            if (question) {
                hasQuestion = true;
                questionBlock.append(line).append('\n');
            } else if (hasQuestion) {
                questionBlock.append(line).append('\n');
            } else {
                groupContext.append(line).append('\n');
            }
            if (groupContext.length() + questionBlock.length() > MAX_CHUNK) throw invalid();
        }
        flush(result, part, group, groupContext, questionBlock, hasQuestion);
        if (result.isEmpty()) throw invalid();
        return List.copyOf(result);
    }

    private static void flush(List<DocumentParser.Passage> result, String part, String group,
                              StringBuilder context, StringBuilder block, boolean hasQuestion) {
        if (block.isEmpty() && context.isEmpty()) return;
        String completeMarker = hasQuestion && !group.isBlank() && !context.isEmpty()
                && context.length() + block.length() <= 7_000 ? "\n[PASSAGE_CONTEXT_COMPLETE]" : "";
        String text = (part + "\n" + group + "\n" + context + completeMarker + "\n" + block).strip();
        result.add(new DocumentParser.Passage(null, text));
        block.setLength(0);
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                "Expected a readable DOCX with text blocks up to 12,000 characters");
    }
}
