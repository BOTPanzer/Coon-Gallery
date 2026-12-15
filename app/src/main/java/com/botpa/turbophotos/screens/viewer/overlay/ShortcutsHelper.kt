package com.botpa.turbophotos.screens.viewer.overlay

import android.view.View
import com.botpa.turbophotos.gallery.StoragePairs
import com.botpa.turbophotos.util.Orion.set
import com.botpa.turbophotos.util.Storage

class ShortcutsHelper {

    private var overlayShortcuts: MutableSet<OverlayShortcut> = LinkedHashSet()

    val hasProperties: Boolean get() = overlayShortcuts.contains(OverlayShortcut.Properties)
    val hasShare: Boolean get() = overlayShortcuts.contains(OverlayShortcut.Share)
    val hasEdit: Boolean get() = overlayShortcuts.contains(OverlayShortcut.Edit)
    val hasFavourite: Boolean get() = overlayShortcuts.contains(OverlayShortcut.Favourite)
    val hasTrash: Boolean get() = overlayShortcuts.contains(OverlayShortcut.Trash)

    fun updateState() {
        overlayShortcuts.set(OverlayShortcut.Properties, Storage.getBool(StoragePairs.VIEWER_SHOW_PROPERTIES))
        overlayShortcuts.set(OverlayShortcut.Edit, Storage.getBool(StoragePairs.VIEWER_SHOW_EDIT))
        overlayShortcuts.set(OverlayShortcut.Share, Storage.getBool(StoragePairs.VIEWER_SHOW_SHARE))
        overlayShortcuts.set(OverlayShortcut.Favourite, Storage.getBool(StoragePairs.VIEWER_SHOW_FAVOURITE))
        overlayShortcuts.set(OverlayShortcut.Trash, Storage.getBool(StoragePairs.VIEWER_SHOW_TRASH))
    }

    fun visibilityOf(button: OverlayShortcut): Int {
        return if (overlayShortcuts.contains(button)) View.VISIBLE else View.GONE
    }

}
