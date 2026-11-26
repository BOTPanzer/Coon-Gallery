package com.botpa.turbophotos.gallery.modals.core

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.drawable.DrawableCompat
import com.botpa.turbophotos.util.Orion
import com.google.android.material.dialog.MaterialAlertDialogBuilder

open class CustomDialog(protected val context: Context, private val resource: Int) {

    //Views
    protected lateinit var root: View

    //Dialog
    protected lateinit var dialog: AlertDialog


    //Init
    protected open fun onInitStart() {}

    protected open fun initDialog(builder: MaterialAlertDialogBuilder): MaterialAlertDialogBuilder {
        return builder
    }

    protected open fun initViews() {}

    protected open fun initListeners() {}

    protected open fun onInitEnd() {}

    //Show
    fun buildAndShow() {
        //Init root
        root = LayoutInflater.from(context).inflate(resource, null)

        //Start
        onInitStart()

        //Init views
        initViews()

        //Init dialog
        dialog = initDialog(MaterialAlertDialogBuilder(context).setView(root)).show()

        //Update background color
        val backgroundColor = Orion.getColorFromAttribute(context, com.google.android.material.R.attr.colorSurfaceContainerLow)
        val decorBg = dialog.window?.decorView?.background
        val innerDrawable = (decorBg as? android.graphics.drawable.InsetDrawable)?.drawable ?: decorBg
        if (innerDrawable != null) {
            innerDrawable.mutate()
            if (innerDrawable is com.google.android.material.shape.MaterialShapeDrawable) {
                innerDrawable.fillColor = ColorStateList.valueOf(backgroundColor)
            } else {
                DrawableCompat.setTint(innerDrawable, backgroundColor)
            }
            decorBg?.invalidateSelf()
        }

        //Init listeners
        initListeners()

        //End
        onInitEnd()
    }

    fun hide() {
        dialog.cancel()
    }

}