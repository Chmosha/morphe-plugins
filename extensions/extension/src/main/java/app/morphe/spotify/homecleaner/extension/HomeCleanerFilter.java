package app.morphe.spotify.homecleaner.extension;

import android.util.Log;
import java.util.Iterator;
import java.util.List;

/**
 * Runtime entrypoints invoked by the Morphe bytecode hooks on Spotify's Home protobuf models.
 */
@SuppressWarnings("unused")
public final class HomeCleanerFilter {
    private static final String TAG = "SpotifyHomeCleaner";
    private static final int FEATURE_TYPE_SHORTCUTS = 2;

    private HomeCleanerFilter() {
    }

    /**
     * Hooked into {@code HomeStructure}'s {@code sections_} getter.
     */
    public static void filterHomeSections(Object sectionsObj) {
        if (!(sectionsObj instanceof List<?>)) return;
        List<?> sections = (List<?>) sectionsObj;
        if (sections.isEmpty()) return;

        Object first = sections.get(0);
        if (first == null) return;
        String className = first.getClass().getName();
        if (!className.endsWith(".Section")) return;

        try {
            ReflectionUtils.makeProtobufListMutable(sections);
            for (Iterator<?> it = sections.iterator(); it.hasNext(); ) {
                Object section = it.next();
                if (section != null && shouldRemoveSection(section)) {
                    it.remove();
                }
            }
        } catch (Throwable ex) {
            Log.w(TAG, "filterHomeSections failed", ex);
        }
    }

    /**
     * Hooked into {@code Provided}'s {@code items_} getter for mixed shelves (e.g. Featured Charts).
     */
    public static void filterHomeItems(Object itemsObj) {
        if (!HomeFilterConfig.isHideRegionalContent()) return;
        if (!(itemsObj instanceof List<?>)) return;
        List<?> items = (List<?>) itemsObj;
        if (items.isEmpty()) return;

        try {
            ReflectionUtils.makeProtobufListMutable(items);
            for (Iterator<?> it = items.iterator(); it.hasNext(); ) {
                Object item = it.next();
                if (item != null && RegionalContentMatcher.matchesRegionalText(ReflectionUtils.collectReadableStrings(item))) {
                    it.remove();
                }
            }
        } catch (Throwable ex) {
            Log.w(TAG, "filterHomeItems failed", ex);
        }
    }

    private static boolean shouldRemoveSection(Object section) {
        int featureCase = ReflectionUtils.getIntFieldOrDefault(section, "featureTypeCase_", -1);
        Object featureType = ReflectionUtils.getFieldOrNull(section, "featureType_");
        Object sectionInfo = ReflectionUtils.getFieldOrNull(section, "sectionInfo_");

        List<String> headingTexts = new java.util.ArrayList<>();
        if (sectionInfo != null) {
            headingTexts.addAll(ReflectionUtils.collectReadableStrings(sectionInfo));
        }
        if (featureType != null) {
            Object heading = ReflectionUtils.getFieldOrNull(featureType, "heading_");
            if (heading != null) {
                headingTexts.addAll(ReflectionUtils.collectReadableStrings(heading));
            }
        }

        if (RegionalContentMatcher.isCustomBlockedSection(headingTexts)) {
            return true;
        }

        // Keep user's top shortcuts and personal mixes intact.
        if (featureCase == FEATURE_TYPE_SHORTCUTS || RegionalContentMatcher.isPersonalSectionTitle(headingTexts)) {
            return false;
        }

        if (HomeFilterConfig.isHideDiscoveryShelves() && RegionalContentMatcher.isDiscoverySectionTitle(headingTexts)) {
            return true;
        }

        if (HomeFilterConfig.isHideAllFeaturedCharts() && RegionalContentMatcher.isFeaturedChartsTitle(headingTexts)) {
            return true;
        }

        if (HomeFilterConfig.isHideEditorialShelves() && RegionalContentMatcher.isEditorialMoodTitle(headingTexts)) {
            return true;
        }

        if (HomeFilterConfig.isHideRegionalContent() && featureType != null) {
            // Filter nested items in-place when possible; drop the shelf if it becomes empty or all-regional.
            boolean hadItemsList = filterNestedItems(featureType);
            if (hadItemsList && isNestedItemsEmpty(featureType)) {
                return true;
            }
            if (RegionalContentMatcher.matchesRegionalText(headingTexts)) {
                return true;
            }
            if (!RegionalContentMatcher.isFeaturedChartsTitle(headingTexts)
                    && RegionalContentMatcher.matchesRegionalText(ReflectionUtils.collectReadableStrings(featureType))) {
                return true;
            }
        }

        return false;
    }

    private static boolean filterNestedItems(Object featureType) {
        Object items = findItemsList(featureType);
        if (!(items instanceof List<?>)) return false;
        List<?> list = (List<?>) items;
        if (list.isEmpty()) return true;

        ReflectionUtils.makeProtobufListMutable(list);
        for (Iterator<?> it = list.iterator(); it.hasNext(); ) {
            Object item = it.next();
            if (item != null && RegionalContentMatcher.matchesRegionalText(ReflectionUtils.collectReadableStrings(item))) {
                it.remove();
            }
        }
        return true;
    }

    private static boolean isNestedItemsEmpty(Object featureType) {
        Object items = findItemsList(featureType);
        return items instanceof List<?> && ((List<?>) items).isEmpty();
    }

    private static Object findItemsList(Object featureType) {
        Object direct = ReflectionUtils.getFieldOrNull(featureType, "items_");
        if (direct instanceof List<?>) return direct;

        Object itemSource = ReflectionUtils.getFieldOrNull(featureType, "itemSource_");
        Object source = ReflectionUtils.getFieldOrNull(itemSource, "source_");
        Object providedItems = ReflectionUtils.getFieldOrNull(source, "items_");
        if (providedItems instanceof List<?>) return providedItems;

        return null;
    }
}
