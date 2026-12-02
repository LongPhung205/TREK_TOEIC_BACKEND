package com.phungvanlong.trektoeic.ai.memory;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public enum KnownTestSeries {
    ETS_2026("ETS_2026", "ETS", 2026, "ETS 2026", "\\bets[\\s_-]*2026\\b"),
    ETS_2024("ETS_2024", "ETS", 2024, "ETS 2024", "\\bets[\\s_-]*2024\\b"),
    ETS_2023("ETS_2023", "ETS", 2023, "ETS 2023", "\\bets[\\s_-]*2023\\b"),
    ETS_2022("ETS_2022", "ETS", 2022, "ETS 2022", "\\bets[\\s_-]*2022\\b"),
    ETS_2020("ETS_2020", "ETS", 2020, "ETS 2020", "\\bets[\\s_-]*2020\\b"),
    ETS_2019("ETS_2019", "ETS", 2019, "ETS 2019", "\\bets[\\s_-]*2019\\b"),
    ETS_2018("ETS_2018", "ETS", 2018, "ETS 2018", "\\bets[\\s_-]*2018\\b"),
    HACKER_3("HACKER_3", "HACKER", 2023, "Hacker 3",
            "\\bhackers?(?:\\s*toeic)?(?:\\s*(?:book|volume|vol))?[\\s_-]*3\\b"),
    HACKER_2("HACKER_2", "HACKER", 2022, "Hacker 2",
            "\\bhackers?(?:\\s*toeic)?(?:\\s*(?:book|volume|vol))?[\\s_-]*2\\b");

    private final String code;
    private final String exam;
    private final int year;
    private final String displayName;
    private final Pattern aliasPattern;

    KnownTestSeries(String code, String exam, int year, String displayName, String aliasPattern) {
        this.code = code;
        this.exam = exam;
        this.year = year;
        this.displayName = displayName;
        this.aliasPattern = Pattern.compile(aliasPattern, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    public String code() {
        return code;
    }

    public String exam() {
        return exam;
    }

    public int year() {
        return year;
    }

    public String displayName() {
        return displayName;
    }

    public static Optional<KnownTestSeries> detect(String text) {
        String normalized = normalize(text);
        for (KnownTestSeries series : values()) {
            if (series.aliasPattern.matcher(normalized).find()) return Optional.of(series);
        }
        return Optional.empty();
    }

    public static Optional<KnownTestSeries> fromCode(String code) {
        if (code == null) return Optional.empty();
        for (KnownTestSeries series : values()) {
            if (series.code.equalsIgnoreCase(code)) return Optional.of(series);
        }
        return Optional.empty();
    }

    private static String normalize(String text) {
        if (text == null) return "";
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }
}
