package app.morphe.spotify.homecleaner.patches.spotify.home

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.fieldAccess
import com.android.tools.smali.dexlib2.Opcode

internal const val EXTENSION_PACKAGE = "Lapp/morphe/spotify/homecleaner/extension"
internal const val FILTER_CLASS = "$EXTENSION_PACKAGE/HomeCleanerFilter;"
internal const val CONFIG_CLASS = "$EXTENSION_PACKAGE/HomeFilterConfig;"

internal object CasitaHomeStructureFingerprint : Fingerprint(
    definingClass = "Lcom/spotify/casita/v1/resolved/HomeStructure;",
    filters = listOf(fieldAccess(name = "sections_", opcode = Opcode.IGET_OBJECT)),
)

internal object LegacyHomeStructureFingerprint : Fingerprint(
    definingClass = "/homeapi/proto/HomeStructure;",
    filters = listOf(fieldAccess(name = "sections_", opcode = Opcode.IGET_OBJECT)),
)

internal object CasitaProvidedItemsFingerprint : Fingerprint(
    definingClass = "Lcom/spotify/casita/v1/resolved/Provided;",
    filters = listOf(fieldAccess(name = "items_", opcode = Opcode.IGET_OBJECT)),
)

internal object ConfigHideRegionalContentFingerprint : Fingerprint(
    definingClass = CONFIG_CLASS,
    name = "isHideRegionalContent",
)

internal object ConfigHideDiscoveryShelvesFingerprint : Fingerprint(
    definingClass = CONFIG_CLASS,
    name = "isHideDiscoveryShelves",
)

internal object ConfigHideEditorialShelvesFingerprint : Fingerprint(
    definingClass = CONFIG_CLASS,
    name = "isHideEditorialShelves",
)

internal object ConfigHideAllFeaturedChartsFingerprint : Fingerprint(
    definingClass = CONFIG_CLASS,
    name = "isHideAllFeaturedCharts",
)

internal object ConfigCustomBlockedSectionsFingerprint : Fingerprint(
    definingClass = CONFIG_CLASS,
    name = "getCustomBlockedSections",
)

internal object ConfigCustomBlockedKeywordsFingerprint : Fingerprint(
    definingClass = CONFIG_CLASS,
    name = "getCustomBlockedKeywords",
)
