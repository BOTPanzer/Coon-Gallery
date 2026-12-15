package com.botpa.turbophotos.screens.viewer

import android.Manifest
import android.annotation.SuppressLint
import android.app.ComponentCaller
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Rational
import android.view.View
import android.view.ViewGroup.MarginLayoutParams
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SnapHelper
import com.botpa.turbophotos.R
import com.botpa.turbophotos.gallery.BaseActivity
import com.botpa.turbophotos.gallery.Library
import com.botpa.turbophotos.gallery.Library.ActionEvent
import com.botpa.turbophotos.gallery.StoragePairs
import com.botpa.turbophotos.gallery.data.Album
import com.botpa.turbophotos.gallery.data.Item
import com.botpa.turbophotos.gallery.options.OptionsGroup
import com.botpa.turbophotos.gallery.options.OptionsItem
import com.botpa.turbophotos.gallery.options.OptionsManager
import com.botpa.turbophotos.gallery.PermissionType
import com.botpa.turbophotos.gallery.actions.ActionResult
import com.botpa.turbophotos.gallery.views.ZoomableLayout
import com.botpa.turbophotos.screens.video.VideoActivity
import com.botpa.turbophotos.screens.viewer.overlay.OverlayShortcut
import com.botpa.turbophotos.screens.viewer.overlay.ShortcutsHelper
import com.botpa.turbophotos.screens.viewer.properties.PropertiesDrawer
import com.botpa.turbophotos.util.Orion
import com.botpa.turbophotos.util.Storage

@SuppressLint("SetTextI18n", "NotifyDataSetChanged")
class ViewerActivity : BaseActivity() {

      /*$$$$$              /$$     /$$            /$$   /$$
     /$$__  $$            | $$    |__/           |__/  | $$
    | $$  \ $$  /$$$$$$$ /$$$$$$   /$$ /$$    /$$ /$$ /$$$$$$   /$$   /$$
    | $$$$$$$$ /$$_____/|_  $$_/  | $$|  $$  /$$/| $$|_  $$_/  | $$  | $$
    | $$__  $$| $$        | $$    | $$ \  $$/$$/ | $$  | $$    | $$  | $$
    | $$  | $$| $$        | $$ /$$| $$  \  $$$/  | $$  | $$ /$$| $$  | $$
    | $$  | $$|  $$$$$$$  |  $$$$/| $$   \  $/   | $$  |  $$$$/|  $$$$$$$
    |__/  |__/ \_______/   \___/  |__/    \_/    |__/   \___/   \____  $$
                                                                /$$  | $$
                                                               |  $$$$$$/
                                                                \_____*/

    //Activity
    override val permissions: List<PermissionType> = listOf(PermissionType.Storage, PermissionType.Media)
    override val contentViewResource: Int = R.layout.viewer_screen

    private var isInit = false
    private var isViewingExternal: Boolean = false
    private var isInPiP: Boolean = false

    //Permissions
    private val requestPermissionMedia = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted: Map<String, Boolean> ->
        permissionManager.notifyPermissionChanged(PermissionType.Media)
        checkPermissions()
    }

    //Events
    private val onAction = ActionEvent { action -> this.manageAction(action) }

    /*$    /$$ /$$
   | $$   | $$|__/
   | $$   | $$ /$$  /$$$$$$  /$$  /$$  /$$  /$$$$$$   /$$$$$$
   |  $$ / $$/| $$ /$$__  $$| $$ | $$ | $$ /$$__  $$ /$$__  $$
    \  $$ $$/ | $$| $$$$$$$$| $$ | $$ | $$| $$$$$$$$| $$  \__/
     \  $$$/  | $$| $$_____/| $$ | $$ | $$| $$_____/| $$
      \  $/   | $$|  $$$$$$$|  $$$$$/$$$$/|  $$$$$$$| $$
       \_/    |__/ \_______/ \_____/\___/  \_______/|_*/

    //List
    private lateinit var viewerLayoutManager: ViewerLayoutManager
    private lateinit var viewerAdapter: ViewerAdapter

    private lateinit var gallery: List<Item>
    private var currentIndexInGallery = -1

    private val viewerItems: MutableList<Item> = ArrayList()
    private var currentIndexInViewer = -1

    private var useInternalVideoPlayer: Boolean = true

    private lateinit var currentItem: Item

    private lateinit var viewerList: RecyclerView

    //Overlay
    private lateinit var overlayLayout: View
    private lateinit var overlayTitle: TextView
    private lateinit var overlayIsFavourite: View

    //Overlay shortcuts
    private var shortcutsHelper: ShortcutsHelper = ShortcutsHelper()

    private lateinit var overlayInfo: View
    private lateinit var overlayEdit: View
    private lateinit var overlayShare: View
    private lateinit var overlayFavourite: View
    private lateinit var overlayFavouriteImage: ImageView
    private lateinit var overlayTrash: View
    private lateinit var overlayTrashImage: ImageView
    private lateinit var overlayOptions: View

      /*$$$$$              /$$     /$$
     /$$__  $$            | $$    |__/
    | $$  \ $$  /$$$$$$  /$$$$$$   /$$  /$$$$$$  /$$$$$$$   /$$$$$$$
    | $$  | $$ /$$__  $$|_  $$_/  | $$ /$$__  $$| $$__  $$ /$$_____/
    | $$  | $$| $$  \ $$  | $$    | $$| $$  \ $$| $$  \ $$|  $$$$$$
    | $$  | $$| $$  | $$  | $$ /$$| $$| $$  | $$| $$  | $$ \____  $$
    |  $$$$$$/| $$$$$$$/  |  $$$$/| $$|  $$$$$$/| $$  | $$ /$$$$$$$/
     \______/ | $$____/    \___/  |__/ \______/ |__/  |__/|_______/
              | $$
              | $$
              |_*/

    private val options: MutableList<OptionsGroup> = ArrayList()
    private lateinit var optionsManager: OptionsManager

    private lateinit var optionProperties: OptionsItem
    private lateinit var optionRename: OptionsItem
    private lateinit var optionEdit: OptionsItem
    private lateinit var optionShare: OptionsItem
    private lateinit var optionSetAs: OptionsItem
    private lateinit var optionPiP: OptionsItem
    private lateinit var optionFavourite: OptionsItem
    private lateinit var optionUnfavourite: OptionsItem
    private lateinit var optionMove: OptionsItem
    private lateinit var optionCopy: OptionsItem
    private lateinit var optionTrash: OptionsItem
    private lateinit var optionRestore: OptionsItem
    private lateinit var optionDelete: OptionsItem



      /*$$$$$              /$$     /$$            /$$   /$$
     /$$__  $$            | $$    |__/           |__/  | $$
    | $$  \ $$  /$$$$$$$ /$$$$$$   /$$ /$$    /$$ /$$ /$$$$$$   /$$   /$$
    | $$$$$$$$ /$$_____/|_  $$_/  | $$|  $$  /$$/| $$|_  $$_/  | $$  | $$
    | $$__  $$| $$        | $$    | $$ \  $$/$$/ | $$  | $$    | $$  | $$
    | $$  | $$| $$        | $$ /$$| $$  \  $$$/  | $$  | $$ /$$| $$  | $$
    | $$  | $$|  $$$$$$$  |  $$$$/| $$   \  $/   | $$  |  $$$$/|  $$$$$$$
    |__/  |__/ \_______/   \___/  |__/    \_/    |__/   \___/   \____  $$
                                                                /$$  | $$
                                                               |  $$$$$$/
                                                                \_____*/

    //Activity
    override fun onBeforeInitViews() {
        //Add events
        Library.addOnActionEvent(onAction)

        //Init options
        optionsManager = OptionsManager(this, options, backManager) { onUpdateOptions() }
    }

    override fun onInitViews() {
        //List
        viewerList = findViewById(R.id.list)

        //Overlay
        overlayLayout = findViewById(R.id.overlayLayout)
        overlayTitle = findViewById(R.id.overlayTitle)
        overlayIsFavourite = findViewById(R.id.overlayIsFavourite)

        //Overlay buttons
        overlayInfo = findViewById(R.id.overlayInfo)
        overlayEdit = findViewById(R.id.overlayEdit)
        overlayShare = findViewById(R.id.overlayShare)
        overlayFavourite = findViewById(R.id.overlayFavourite)
        overlayFavouriteImage = findViewById(R.id.overlayFavouriteImage)
        overlayTrash = findViewById(R.id.overlayTrash)
        overlayTrashImage = findViewById(R.id.overlayTrashImage)
        overlayOptions = findViewById(R.id.overlayOptions)


        //Insets (overlay)
        Orion.addInsetsChangedListener(
            findViewById(R.id.overlayIndent),
            intArrayOf(WindowInsetsCompat.Type.systemBars())
        ) { view: View, insets: Insets, percent: Float ->
            //Ignore if no margins
            if (insets.top <= 0 && insets.bottom <= 0) return@addInsetsChangedListener

            //Update margins
            val params = view.layoutParams as MarginLayoutParams
            params.setMargins(insets.left, insets.top, insets.right, insets.bottom)
            view.layoutParams = params

            //Album list notifications bar margin
            if (viewerAdapter.bottomMargin == 0) {
                viewerAdapter.bottomMargin = insets.bottom
                viewerAdapter.notifyDataSetChanged()
            }
        }

        //Insets (options layout)
        Orion.addInsetsChangedListener(
            optionsManager.layout,
            intArrayOf(WindowInsetsCompat.Type.systemBars())
        )
    }

    override fun onInitListeners() {
        //Overlay
        overlayInfo.setOnClickListener { optionProperties.action.invoke() }

        overlayEdit.setOnClickListener { optionEdit.action.invoke() }

        overlayShare.setOnClickListener { optionShare.action.invoke() }

        overlayFavourite.setOnClickListener { (if (currentItem.isFavourite) optionUnfavourite else optionFavourite).action.invoke() }

        overlayTrash.setOnClickListener { (if (currentItem.isTrashed) optionRestore else optionTrash).action.invoke() }

        overlayOptions.setOnClickListener { optionsManager.toggle(true) }

        //Options
        optionRename = OptionsItem(R.drawable.icon_action_rename, R.string.context_option_rename) {
            //Rename
            Library.renameItem(this, currentItem)
        }

        optionEdit = OptionsItem(R.drawable.icon_action_edit, R.string.context_option_edit) {
            //Edit
            Library.editItem(this, currentItem)
        }

        optionShare = OptionsItem(R.drawable.icon_action_share, R.string.context_option_share) {
            //Share
            Library.shareItems(this, arrayOf(currentItem))
        }

        optionSetAs = OptionsItem(R.drawable.icon_action_wallpaper, R.string.context_option_set) {
            //Set as
            Library.setItemAs(this, currentItem)
        }

        optionPiP = OptionsItem(R.drawable.icon_action_pip, R.string.context_option_pip) {
            //Create params
            val p = PictureInPictureParams.Builder()
            try {
                val image = (viewerList.findViewHolderForAdapterPosition(currentIndexInViewer) as ViewerAdapter.ItemHolder).image
                p.setAspectRatio(Rational(image.width, image.height))
            } catch (_: Exception) {
                p.setAspectRatio(Rational(9, 16))
            }

            //Enter PiP
            isInPiP = enterPictureInPictureMode(p.build())
        }

        optionProperties = OptionsItem(R.drawable.icon_action_properties, R.string.viewer_option_properties) {
            //Toggle properties
            PropertiesDrawer(this, currentItem).buildAndShow()
        }

        optionFavourite = OptionsItem(R.drawable.icon_action_favourite_on, R.string.context_option_favourite) {
            //Add to favourites
            favouriteItems(arrayOf(currentItem))
        }

        optionUnfavourite = OptionsItem(R.drawable.icon_action_favourite_off, R.string.context_option_unfavourite) {
            //Remove from favourites
            unfavouriteItems(arrayOf(currentItem))
        }

        optionMove = OptionsItem(R.drawable.icon_action_move, R.string.context_option_move) {
            //Move items
            Library.moveItems(this, arrayOf(currentItem))
        }

        optionCopy = OptionsItem(R.drawable.icon_action_copy, R.string.context_option_copy) {
            //Copy items
            Library.copyItems(this, arrayOf(currentItem))
        }

        optionTrash = OptionsItem(R.drawable.icon_action_trash, R.string.context_option_trash) {
            //Move to trash
            trashItems(arrayOf(currentItem))
        }

        optionRestore = OptionsItem(R.drawable.icon_action_restore, R.string.context_option_restore) {
            //Restore from trash
            restoreItems(arrayOf(currentItem))
        }

        optionDelete = OptionsItem(R.drawable.icon_action_delete, R.string.context_option_delete) {
            //Delete item
            Library.deleteItems(this, arrayOf(currentItem))
        }
    }

    override fun onAfterInitViews() {
        //Hide overlay
        overlayLayout.visibility = View.GONE

        //Init components
        initViewerList()
    }

    override fun onRequestPermission(permission: PermissionType) {
        when (permission) {
            //Storage
            PermissionType.Storage -> {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.fromParts("package", packageName, null)
                startActivity(intent)
            }
            //Media
            PermissionType.Media -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestPermissionMedia.launch(arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO))
                } else {
                    requestPermissionMedia.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE))
                }
            }
            //Other
            else -> {}
        }
    }

    override fun onPermissionsGranted() {
        //Show overlay
        overlayLayout.visibility = View.VISIBLE

        //Check if intent is valid
        val intent = getIntent()
        if (intent == null) {
            finish()
            return
        }

        //Handle intent
        handleIntent(intent)

        //Update overlay buttons
        updateOverlayButtons()

        //Mark as init
        isInit = true
    }

    override fun onDestroy() {
        super.onDestroy()

        //Remove events
        Library.removeOnActionEvent(onAction)
    }

    override fun onResume() {
        super.onResume()

        //Update viewer settings
        useInternalVideoPlayer = Storage.getBool(StoragePairs.VIDEO_USE_INTERNAL_PLAYER)

        //Update overlay settings
        shortcutsHelper.updateState()

        //Check for permissions
        if (!permissionManager.hasAllPermissions) {
            if (!permissionManager.hasPermission(PermissionType.Storage)) {
                permissionManager.notifyPermissionChanged(PermissionType.Storage)
            }
            checkPermissions()
            return
        }

        //Not init
        if (!isInit) return

        //Check if current item was modified
        if (currentItem.updateLastModified()) {
            //Item was modified -> Refresh viewer & sort library
            viewerAdapter.notifyItemChanged(currentIndexInViewer)
            Library.sort()
        }

        //Update overlay buttons
        updateOverlayButtons()
    }

    override fun onNewIntent(intent: Intent, caller: ComponentCaller) {
        super.onNewIntent(intent, caller)

        //Handle intent
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        //Check if intent has data (an external app requested to view a file)
        val uri: Uri? = intent.data
        if (uri != null) {
            //Viewing external file
            isViewingExternal = true

            //Init gallery list
            val items: MutableList<Item> = ArrayList()
            gallery = items

            //Create item from uri & add it to list
            items.add(Item.createFromUri(this, uri, Album("Temp")))

            //Select first item
            selectItem(0)
        } else {
            //Viewing gallery item
            isViewingExternal = false

            //Init gallery list
            gallery = Library.gallery.items

            //Check if intent has item index
            val index = intent.getIntExtra("index", -1)
            if (index < 0) {
                finish()
                return
            }
            selectItem(index)
        }
    }

    //Events
    private fun manageAction(action: ActionResult) {
        //Check if gallery is empty
        if (gallery.isEmpty()) {
            //Is empty -> Close viewer
            finish()
            return
        }

        //Check if current item was removed
        var newSelectedItemIndex = gallery.indexOf(viewerItems[currentIndexInViewer])
        if (newSelectedItemIndex == -1) {
            //Item was removed -> Select closest possible
            newSelectedItemIndex = if (currentIndexInGallery >= gallery.size) gallery.size - 1 else currentIndexInGallery
        }

        //Update selected item
        selectItem(newSelectedItemIndex)
    }

     /*$    /$$ /$$
    | $$   | $$|__/
    | $$   | $$ /$$  /$$$$$$  /$$  /$$  /$$  /$$$$$$   /$$$$$$
    |  $$ / $$/| $$ /$$__  $$| $$ | $$ | $$ /$$__  $$ /$$__  $$
     \  $$ $$/ | $$| $$$$$$$$| $$ | $$ | $$| $$$$$$$$| $$  \__/
      \  $$$/  | $$| $$_____/| $$ | $$ | $$| $$_____/| $$
       \  $/   | $$|  $$$$$$$|  $$$$$/$$$$/|  $$$$$$$| $$
        \_/    |__/ \_______/ \_____/\___/  \_______/|_*/

    //Viewer
    private fun initViewerList() {
        //Init layout manager
        viewerLayoutManager = ViewerLayoutManager(this)
        viewerLayoutManager.setOrientation(RecyclerView.HORIZONTAL)
        viewerList.setLayoutManager(viewerLayoutManager)

        //Init adapter
        viewerAdapter = ViewerAdapter(this, viewerItems, true, 0)
        viewerList.setAdapter(viewerAdapter)

        //Add adapter listeners
        viewerAdapter.onClick = { zoom: ZoomableLayout, image: ImageView, position: Int ->
            toggleOverlay(!overlayLayout.isVisible)
        }
        viewerAdapter.onZoomChanged = { zoom: ZoomableLayout, image: ImageView, position: Int ->
            //Enable scrolling only if not zoomed and one finger is over
            viewerLayoutManager.setScrollEnabled(zoom.zoom <= 1 && zoom.pointers <= 1)
        }
        viewerAdapter.onPointersChanged = { zoom: ZoomableLayout, image: ImageView, position: Int ->
            //Enable scrolling only if not zoomed and one finger is over
            viewerLayoutManager.setScrollEnabled(zoom.zoom <= 1 && zoom.pointers <= 1)
        }
        viewerAdapter.onPlay = { zoom: ZoomableLayout, image: ImageView, position: Int ->
            val intent = if (useInternalVideoPlayer) {
                //Play in internal player
                Intent(this, VideoActivity::class.java)
            } else {
                //Play in external player
                Intent(Intent.ACTION_VIEW)
            }
            intent.setDataAndType(Uri.fromFile(currentItem.file), currentItem.mimeType)
            startActivity(intent)
        }

        //Create snap helper
        val snapHelper: SnapHelper = PagerSnapHelper()
        snapHelper.attachToRecyclerView(viewerList)

        //Add snap helper listener
        viewerList.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE && viewerLayoutManager.canScrollHorizontally()) {
                    //Get position
                    val view = snapHelper.findSnapView(viewerLayoutManager)
                    val position = if (view != null) viewerLayoutManager.getPosition(view) else -1
                    if (position == -1) return

                    //Check what to do
                    if (position < currentIndexInViewer) {
                        //Previous
                        viewerLayoutManager.setScrollEnabled(false)
                        selectItem(currentIndexInGallery - 1)
                    } else if (position > currentIndexInViewer) {
                        //Next
                        viewerLayoutManager.setScrollEnabled(false)
                        selectItem(currentIndexInGallery + 1)
                    }
                }
                super.onScrollStateChanged(recyclerView, newState)
            }
        })
    }

    //Overlay
    private fun toggleOverlay(show: Boolean) {
        if (show) {
            //Show
            viewerAdapter.toggleOverlay(true, viewerList)
            Orion.animateShow(overlayLayout, 500)
            Orion.toggleSystemUI(this, true)
        } else {
            //Hide
            viewerAdapter.toggleOverlay(false, viewerList)
            Orion.animateHide(overlayLayout, 500)
            Orion.toggleSystemUI(this, false)
        }
    }

    private fun updateOverlayButtons() {
        overlayInfo.visibility = shortcutsHelper.visibilityOf(OverlayShortcut.Properties)
        overlayEdit.visibility = shortcutsHelper.visibilityOf(OverlayShortcut.Edit)
        overlayShare.visibility = shortcutsHelper.visibilityOf(OverlayShortcut.Share)
        overlayFavourite.visibility = shortcutsHelper.visibilityOf(OverlayShortcut.Favourite)
        overlayTrash.visibility = shortcutsHelper.visibilityOf(OverlayShortcut.Trash)
    }

    //Current item
    private fun selectItem(index: Int) {
        //Empty viewer gallery
        if (gallery.isEmpty()) {
            finish()
            return
        }

        //Fix index overflow
        var index = index
        index = Math.clamp(index.toLong(), 0, gallery.size - 1)

        //Create return intent (to scroll album list to current item on close)
        val returnIntent = Intent()
        returnIntent.putExtra("index", index)
        setResult(RESULT_OK, returnIntent)

        //Reset viewer items
        viewerItems.clear()
        currentIndexInGallery = index
        currentIndexInViewer = 0

        //Add items to viewer list
        if (index > 0) {
            //Has item before -> Add it
            viewerItems.add(gallery[index - 1])
            currentIndexInViewer++
        }
        viewerItems.add(gallery[index])
        if (index < gallery.size - 1) {
            //Has item after -> Add it
            viewerItems.add(gallery[index + 1])
        }

        //Get current image, update adapter & select it
        currentItem = viewerItems[currentIndexInViewer]
        viewerAdapter.notifyDataSetChanged()
        viewerList.scrollToPosition(currentIndexInViewer)
        viewerLayoutManager.setScrollEnabled(true)

        //Change image name & favourite state
        overlayTitle.text = currentItem.name
        overlayIsFavourite.visibility = if (currentItem.isFavourite) View.VISIBLE else View.GONE

        //Update shortcuts
        overlayFavouriteImage.setImageResource(if (currentItem.isFavourite) R.drawable.icon_action_favourite_off else R.drawable.icon_action_favourite_on)
        overlayTrashImage.setImageResource(if (currentItem.isTrashed) R.drawable.icon_action_restore else R.drawable.icon_action_trash)
    }

    //PiP
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)

        //Update state
        isInPiP = isInPictureInPictureMode

        //Check state
        if (!isInPiP && lifecycle.currentState == Lifecycle.State.CREATED) {
            //PiP was destroyed -> Destroy activity
            finish()
        } else {
            //PiP was opened/closed -> Toggle overlay
            toggleOverlay(!isInPiP)
        }
    }

      /*$$$$$              /$$     /$$
     /$$__  $$            | $$    |__/
    | $$  \ $$  /$$$$$$  /$$$$$$   /$$  /$$$$$$  /$$$$$$$   /$$$$$$$
    | $$  | $$ /$$__  $$|_  $$_/  | $$ /$$__  $$| $$__  $$ /$$_____/
    | $$  | $$| $$  \ $$  | $$    | $$| $$  \ $$| $$  \ $$|  $$$$$$
    | $$  | $$| $$  | $$  | $$ /$$| $$| $$  | $$| $$  | $$ \____  $$
    |  $$$$$$/| $$$$$$$/  |  $$$$/| $$|  $$$$$$/| $$  | $$ /$$$$$$$/
     \______/ | $$____/    \___/  |__/ \______/ |__/  |__/|_______/
              | $$
              | $$
              |_*/

    private fun onUpdateOptions() {
        //Get state info
        val isTrashed = currentItem.isTrashed
        val isFavourite = currentItem.isFavourite

        //Update options list
        if (isViewingExternal) {
            //Viewing external file
            if (!isTrashed) {
                options.add(OptionsGroup(mutableListOf<OptionsItem>().apply {
                    if (!shortcutsHelper.hasProperties) {
                        add(optionProperties)
                    }
                    if (!shortcutsHelper.hasEdit) {
                        add(optionEdit)
                    }
                    if (!shortcutsHelper.hasShare) {
                        add(optionShare)
                    }
                    add(optionSetAs)
                    add(optionPiP)
                }))
            }
        } else {
            //Viewing gallery items
            if (!isTrashed) {
                options.add(OptionsGroup(mutableListOf<OptionsItem>().apply {
                    if (!shortcutsHelper.hasProperties) {
                        add(optionProperties)
                    }
                    add(optionRename)
                    if (!shortcutsHelper.hasEdit) {
                        add(optionEdit)
                    }
                    if (!shortcutsHelper.hasShare) {
                        add(optionShare)
                    }
                    add(optionSetAs)
                    add(optionPiP)
                }))
                options.add(OptionsGroup(mutableListOf<OptionsItem>().apply {
                    if (!shortcutsHelper.hasFavourite) {
                        if (isFavourite) {
                            add(optionUnfavourite)
                        } else {
                            add(optionFavourite)
                        }
                    }
                    add(optionMove)
                    add(optionCopy)
                }))
            }
            options.add(OptionsGroup(mutableListOf<OptionsItem>().apply {
                if (!isTrashed) {
                    add(optionTrash)
                } else {
                    add(optionRestore)
                }
                add(optionDelete)
            }))
        }
    }

}
