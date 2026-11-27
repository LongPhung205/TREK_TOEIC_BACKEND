package com.phungvanlong.trektoeic.ai.ingestion;

import com.phungvanlong.trektoeic.ai.ingestion.DocumentParser.Passage;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Sentence-aware chunking shared by PDF, text, Markdown and DOCX ingestion. */
public final class DocumentChunker {
    public static final int MAX_CHARS = 1_800;
    public static final int OVERLAP_CHARS = 180;
    private static final int MAX_FRAGMENT_CHARS = MAX_CHARS - OVERLAP_CHARS - 1;

    private DocumentChunker() {}

    public static List<Passage> split(List<Passage> passages) {
        List<Passage> chunks = new ArrayList<>();
        for (Passage passage : passages) {
            appendChunks(chunks, passage.page(), sentences(passage.text()));
        }
        return List.copyOf(chunks);
    }

    private static void appendChunks(List<Passage> chunks, Integer page, List<String> sentences) {
        StringBuilder current = new StringBuilder();
        for (String sentence : sentences) {
            for (String fragment : splitLongSentence(sentence)) {
                int separator = current.isEmpty() ? 0 : 1;
                if (!current.isEmpty() && current.length() + separator + fragment.length() > MAX_CHARS) {
                    chunks.add(new Passage(page, current.toString().strip()));
                    String overlap = suffixAtWordBoundary(current.toString(), OVERLAP_CHARS);
                    current.setLength(0);
                    if (overlap.length() + 1 + fragment.length() <= MAX_CHARS) {
                        current.append(overlap).append(' ');
                    }
                } else if (separator > 0) {
                    current.append(' ');
                }
                current.append(fragment);
            }
        }
        if (!current.isEmpty()) chunks.add(new Passage(page, current.toString().strip()));
    }

    private static List<String> sentences(String text) {
        var iterator = BreakIterator.getSentenceInstance(Locale.ROOT);
        iterator.setText(text);
        List<String> result = new ArrayList<>();
        for (int start = iterator.first(), end = iterator.next(); end != BreakIterator.DONE;
             start = end, end = iterator.next()) {
            String sentence = text.substring(start, end).strip();
            if (!sentence.isEmpty()) result.add(sentence);
        }
        return result;
    }

    private static List<String> splitLongSentence(String sentence) {
        if (sentence.length() <= MAX_FRAGMENT_CHARS) return List.of(sentence);
        List<String> fragments = new ArrayList<>();
        int start = 0;
        while (start < sentence.length()) {
            int end = Math.min(start + MAX_FRAGMENT_CHARS, sentence.length());
            if (end < sentence.length() && Character.isHighSurrogate(sentence.charAt(end - 1))) end--;
            if (end < sentence.length()) {
                int boundary = end;
                while (boundary > start && !Character.isWhitespace(sentence.charAt(boundary))) boundary--;
                if (boundary > start) end = boundary;
            }
            fragments.add(sentence.substring(start, end).strip());
            start = end;
            while (start < sentence.length() && Character.isWhitespace(sentence.charAt(start))) start++;
        }
        return fragments;
    }

    private static String suffixAtWordBoundary(String text, int maxChars) {
        int start = Math.max(0, text.length() - maxChars);
        if (start > 0 && Character.isLowSurrogate(text.charAt(start))) start++;
        if (start > 0) {
            while (start < text.length() && !Character.isWhitespace(text.charAt(start))) start++;
            while (start < text.length() && Character.isWhitespace(text.charAt(start))) start++;
        }
        return text.substring(start).strip();
    }
}
