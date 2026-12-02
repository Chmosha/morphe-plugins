package app.morphe.spotify.homecleaner.extension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Matches regional/country-specific content, discovery shelves, and generic editorial shelves
 * on Spotify's Home screen.
 */
final class RegionalContentMatcher {
    private static final Set<String> PERSONAL_SECTION_TITLES = new HashSet<>(Arrays.asList(
            "made for you",
            "jump back in",
            "recently played",
            "your top mixes",
            "your playlists",
            "to get you started",
            "pick up where you left off",
            "based on your recent listening",
            "uniquely yours",
            "сделано для вас",
            "недавно прослушано",
            "недавно прослушанные",
            "ваши лучшие миксы",
            "мои плейлисты",
            "чтобы начать"
    ));

    private static final Set<String> DISCOVERY_SECTION_TITLES = new HashSet<>(Arrays.asList(
            "charts",
            "popular albums and singles",
            "popular albums",
            "popular artists",
            "popular radio",
            "trending now near you",
            "trending songs",
            "ЧАРТЫ".toLowerCase(Locale.ROOT),
            "популярные альбомы и синглы",
            "популярные альбомы",
            "популярные исполнители",
            "популярные артисты",
            "популярное радио",
            "в тренде рядом с вами",
            "популярные треки"
    ));

    private static final Set<String> FEATURED_CHARTS_TITLES = new HashSet<>(Arrays.asList(
            "featured charts",
            "избранные чарты"
    ));

    private static final Set<String> EDITORIAL_MOOD_TITLES = new HashSet<>(Arrays.asList(
            "music for concentration",
            "музыка для концентрации",
            "focus",
            "фокус",
            "концентрация",
            "mood",
            "настроение",
            "sleep",
            "сон",
            "chill",
            "workout",
            "тренировка",
            "party",
            "вечеринка"
    ));

    /**
     * Word-boundary patterns for regional South Asian / Indian playlists, languages,
     * industries, and prominent regional chart artists.
     */
    private static final Pattern REGIONAL_KEYWORD_PATTERN = Pattern.compile(
            "\\b(?:"
                    + "india|indian|desi|bollywood|kollywood|tollywood|mollywood|sandalwood|"
                    + "hindi|punjabi|tamil|telugu|haryanvi|marathi|bhojpuri|malayalam|"
                    + "kannada|bengali|gujarati|rajasthani|assamese|odia|odisha|urdu|"
                    + "i-pop|ipop|coke studio|qawwali|ghazal|bhajan|filmi|bhangra|garba|"
                    + "jab baje|dil ke|aashiqui|sanam teri kasam|yeh jawaani hai deewani|"
                    + "raanjhan|do patti|arijit singh|yo yo honey singh|udit narayan|"
                    + "atif aslam|anirudh ravichander|a\\.?r\\.?\\s*rahman|vishal[- ]shekhar|"
                    + "pritam|himesh reshammiya|sachet[- ]parampara|karan aujla|"
                    + "sidhu moose|shubh|rito riba|mithoon|shreya ghoshal|sonu nigam|"
                    + "diljit dosanjh|ap dhillon|badshah|neha kakkar|jubin nautiyal|"
                    + "bintu pabra"
                    + ")\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static volatile List<String> cachedCustomSections;
    private static volatile List<String> cachedCustomKeywords;

    private RegionalContentMatcher() {
    }

    static boolean isPersonalSectionTitle(List<String> headingTexts) {
        for (String text : headingTexts) {
            String norm = normalize(text);
            if (PERSONAL_SECTION_TITLES.contains(norm) || norm.startsWith("more like ") || norm.startsWith("похоже на ")) {
                return true;
            }
        }
        return false;
    }

    static boolean isCustomBlockedSection(List<String> headingTexts) {
        List<String> custom = customSections();
        if (custom.isEmpty()) return false;
        for (String text : headingTexts) {
            String norm = normalize(text);
            for (String blocked : custom) {
                if (norm.contains(blocked)) return true;
            }
        }
        return false;
    }

    static boolean isDiscoverySectionTitle(List<String> headingTexts) {
        for (String text : headingTexts) {
            if (DISCOVERY_SECTION_TITLES.contains(normalize(text))) return true;
        }
        return false;
    }

    static boolean isFeaturedChartsTitle(List<String> headingTexts) {
        for (String text : headingTexts) {
            if (FEATURED_CHARTS_TITLES.contains(normalize(text))) return true;
        }
        return false;
    }

    static boolean isEditorialMoodTitle(List<String> headingTexts) {
        for (String text : headingTexts) {
            if (EDITORIAL_MOOD_TITLES.contains(normalize(text))) return true;
        }
        return false;
    }

    static boolean matchesRegionalText(List<String> texts) {
        List<String> custom = customKeywords();
        for (String text : texts) {
            if (containsIndicScript(text)) return true;
            if (REGIONAL_KEYWORD_PATTERN.matcher(text).find()) return true;
            if (!custom.isEmpty()) {
                String norm = normalize(text);
                for (String kw : custom) {
                    if (norm.contains(kw)) return true;
                }
            }
        }
        return false;
    }

    private static boolean containsIndicScript(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            // Devanagari (0900..097F) through Malayalam (0D00..0D7F) covers Indic scripts.
            if (c >= '\u0900' && c <= '\u0D7F') {
                return true;
            }
        }
        return false;
    }

    private static List<String> customSections() {
        List<String> cached = cachedCustomSections;
        if (cached != null) return cached;
        cached = parseCsv(HomeFilterConfig.getCustomBlockedSections());
        cachedCustomSections = cached;
        return cached;
    }

    private static List<String> customKeywords() {
        List<String> cached = cachedCustomKeywords;
        if (cached != null) return cached;
        cached = parseCsv(HomeFilterConfig.getCustomBlockedKeywords());
        cachedCustomKeywords = cached;
        return cached;
    }

    private static List<String> parseCsv(String raw) {
        if (raw == null || raw.trim().isEmpty()) return java.util.Collections.emptyList();
        List<String> result = new ArrayList<>();
        for (String part : raw.split(",")) {
            String norm = normalize(part);
            if (!norm.isEmpty()) result.add(norm);
        }
        return result;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
