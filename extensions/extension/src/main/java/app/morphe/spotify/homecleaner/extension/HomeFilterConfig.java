package app.morphe.spotify.homecleaner.extension;

/**
 * Compile-time patch options injected by {@code HideRegionalHomePatch}.
 */
public final class HomeFilterConfig {
    private HomeFilterConfig() {
    }

    public static boolean isHideRegionalContent() {
        return true;
    }

    public static boolean isHideDiscoveryShelves() {
        return true;
    }

    public static boolean isHideEditorialShelves() {
        return true;
    }

    public static boolean isHideAllFeaturedCharts() {
        return false;
    }

    public static String getCustomBlockedSections() {
        return "";
    }

    public static String getCustomBlockedKeywords() {
        return "";
    }
}
