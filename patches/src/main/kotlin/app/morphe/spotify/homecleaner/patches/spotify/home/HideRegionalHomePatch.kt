package app.morphe.spotify.homecleaner.patches.spotify.home

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.returnEarly
import app.morphe.spotify.homecleaner.patches.shared.Constants.COMPATIBILITY_SPOTIFY
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference

private fun MutableMethod.hookReturnedObjects(extensionMethod: String) {
    val returnIndices = instructions.withIndex()
        .filter { (_, instruction) -> instruction.opcode == Opcode.RETURN_OBJECT }
        .map { (index, _) -> index }
        .reversed()
    if (returnIndices.isEmpty()) return

    returnIndices.forEach { index ->
        val register = getInstruction<OneRegisterInstruction>(index).registerA
        // Replace RETURN_OBJECT in-place so any branch targeting it executes the hook first.
        replaceInstruction(
            index,
            "invoke-static/range { v$register .. v$register }, $extensionMethod",
        )
        addInstruction(index + 1, "return-object v$register")
    }
}

private fun Fingerprint.hookFieldGetters(fieldName: String, extensionMethod: String): Boolean {
    val classDef = matchOrNull()?.classDef ?: return false
    val getters = classDef.methods.filter { method ->
        method.parameterTypes.isEmpty() &&
            method.returnType.startsWith("L") &&
            method.implementation?.instructions?.any { instruction ->
                instruction.opcode == Opcode.IGET_OBJECT &&
                    instruction.getReference<FieldReference>()?.name == fieldName
            } == true
    }
    if (getters.isEmpty()) return false

    getters.forEach { it.hookReturnedObjects(extensionMethod) }
    return true
}

@Suppress("unused")
val hideRegionalHomePatch = patch(
    name = "Hide regional home clutter",
    description = "Removes regional recommendations, country charts, popular artists/albums, and generic editorial shelves from Spotify Home.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_SPOTIFY)

    extendWith("extensions/extension.mpe")

    val hideRegionalContent by booleanOption(
        key = "hideRegionalContent",
        default = true,
        title = "Hide regional playlists & artists",
        description = "Filters regional cards (India, Bollywood, Kollywood, Tollywood, Punjabi, Tamil, Telugu, Indic scripts, etc.) and auto-hides empty shelves.",
    )

    val hideDiscoveryShelves by booleanOption(
        key = "hideDiscoveryShelves",
        default = true,
        title = "Hide Charts & Popular shelves",
        description = "Hides country-based discovery shelves such as Charts, Popular albums and singles, Popular artists, and Trending.",
    )

    val hideEditorialShelves by booleanOption(
        key = "hideEditorialShelves",
        default = true,
        title = "Hide generic editorial shelves",
        description = "Hides generic mood/focus shelves such as Music for concentration.",
    )

    val hideAllFeaturedCharts by booleanOption(
        key = "hideAllFeaturedCharts",
        default = false,
        title = "Hide Featured Charts completely",
        description = "When off, keeps Global charts inside Featured Charts and removes only regional ones (e.g. India).",
    )

    val customBlockedSections by stringOption(
        key = "customBlockedSections",
        default = "",
        title = "Extra blocked section titles",
        description = "Comma-separated section titles to hide completely (case-insensitive substring match).",
    )

    val customBlockedKeywords by stringOption(
        key = "customBlockedKeywords",
        default = "",
        title = "Extra blocked keywords",
        description = "Comma-separated keywords/artists to filter out from Home cards and shelves.",
    )

    execute {
        val homeHook = "$FILTER_CLASS->filterHomeSections(Ljava/lang/Object;)V"
        val casitaHooked = CasitaHomeStructureFingerprint.hookFieldGetters("sections_", homeHook)
        val legacyHooked = LegacyHomeStructureFingerprint.hookFieldGetters("sections_", homeHook)

        if (!casitaHooked && !legacyHooked) {
            throw PatchException("Could not find Spotify HomeStructure sections getter")
        }

        // Optional item-level hook for mixed shelves (e.g. Featured Charts with India + Global).
        CasitaProvidedItemsFingerprint.hookFieldGetters(
            "items_",
            "$FILTER_CLASS->filterHomeItems(Ljava/lang/Object;)V",
        )

        ConfigHideRegionalContentFingerprint.method.returnEarly(hideRegionalContent == true)
        ConfigHideDiscoveryShelvesFingerprint.method.returnEarly(hideDiscoveryShelves == true)
        ConfigHideEditorialShelvesFingerprint.method.returnEarly(hideEditorialShelves == true)
        ConfigHideAllFeaturedChartsFingerprint.method.returnEarly(hideAllFeaturedCharts == true)
        ConfigCustomBlockedSectionsFingerprint.method.returnEarly(customBlockedSections.orEmpty())
        ConfigCustomBlockedKeywordsFingerprint.method.returnEarly(customBlockedKeywords.orEmpty())
    }
}
