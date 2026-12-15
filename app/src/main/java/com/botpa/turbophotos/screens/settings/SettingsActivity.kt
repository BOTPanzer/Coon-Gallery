package com.botpa.turbophotos.screens.settings

import android.app.Activity
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.botpa.turbophotos.BuildConfig
import com.botpa.turbophotos.R
import com.botpa.turbophotos.gallery.Library
import com.botpa.turbophotos.gallery.data.Link
import com.botpa.turbophotos.gallery.jetpack.CoonTheme
import com.botpa.turbophotos.gallery.jetpack.Group
import com.botpa.turbophotos.gallery.jetpack.GroupDivider
import com.botpa.turbophotos.gallery.jetpack.GroupItem
import com.botpa.turbophotos.gallery.jetpack.GroupItems
import com.botpa.turbophotos.gallery.jetpack.GroupTitle
import com.botpa.turbophotos.gallery.jetpack.Layout
import com.botpa.turbophotos.gallery.jetpack.SimpleButton
import com.botpa.turbophotos.gallery.modals.AlbumsDialog
import com.botpa.turbophotos.gallery.modals.BulletPointsDialog
import com.botpa.turbophotos.gallery.modals.FileExplorerDialog
import com.botpa.turbophotos.gallery.modals.FolderExplorerDialog
import com.botpa.turbophotos.gallery.search.models.DownloadState
import com.botpa.turbophotos.screens.album.AlbumActivity
import com.botpa.turbophotos.screens.home.HomeActivity
import java.io.File
import kotlin.ranges.rangeTo

class SettingsActivity : AppCompatActivity() {

    //View model
    private val view: SettingsViewModel by viewModels()

    //Routes
    object SettingsRoutes {
        const val MAIN = "main"
        const val APP = "app"
        const val METADATA = "metadata"
        const val HOME_SCREEN = "home_screen"
        const val ALBUM_SCREEN = "about_screen"
        const val VIEWER_SCREEN = "viewer_screen"
        const val VIDEO_SCREEN = "video_screen"
    }


    //App
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        //Content
        setContent {
            CoonTheme {
                SettingsLayout()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        //Check if library needs to be reset
        if (view.reloadLibraryOnExit) Library.loadLibrary(this, true)
    }

    //Layout
    @Composable
    private fun SettingsLayout() {
        //Get useful stuff
        val activity = this
        val context = LocalContext.current
        val uriHandler = LocalUriHandler.current

        //Backup actions
        val onCreateBackup = remember {
            {
                //Show select folder dialog
                FolderExplorerDialog(
                    context = activity,
                    allowCreation = true,
                    onSelect = { folder ->
                        view.createSettingsBackup(context, folder)
                    }
                ).buildAndShow()

                //Feedback toast
                Toast.makeText(activity, R.string.settings_message_backup_create_select, Toast.LENGTH_SHORT).show()
            }
        }
        val onChooseBackupFile = remember {
            {
                //Show select file dialog
                FileExplorerDialog(
                    context = activity,
                    fileExtension = "json",
                    onSelect = { file ->
                        view.restoreSettingsBackup(context, activity, file)
                    }
                ).buildAndShow()

                //Feedback toast
                Toast.makeText(activity, R.string.settings_message_backup_restore_select, Toast.LENGTH_SHORT).show()
            }
        }

        //Links actions
        val onShowSearchInfo = remember {
            {
                //Create info dialog
                BulletPointsDialog(
                    context,
                    title = R.string.settings_metadata_natural_info_dialog_title,
                    text = R.string.settings_metadata_natural_info_dialog_description,
                    points = listOf(
                        R.string.settings_metadata_natural_info_dialog_point1,
                        R.string.settings_metadata_natural_info_dialog_point2
                    ),
                    textAfter = R.string.settings_metadata_natural_info_dialog_description_after,
                ).buildAndShow()
            }
        }
        val onShowLinksInfo = remember {
            {
                //Create info dialog
                BulletPointsDialog(
                    context,
                    title = R.string.settings_metadata_links_info_dialog_title,
                    text = R.string.settings_metadata_links_info_dialog_description,
                    points = listOf(
                        R.string.settings_metadata_links_info_dialog_point1,
                        R.string.settings_metadata_links_info_dialog_point2
                    )
                ).buildAndShow()
            }
        }
        val onChooseLinkAlbum = remember<(Int) -> Unit> {
            { index ->
                //Show select album dialog
                AlbumsDialog(
                    context = context,
                    albums = Library.albums,
                    onSelectAlbum = { album ->
                        //Choose album folder
                        val folder = album.albumFolder ?: return@AlbumsDialog
                        view.updateLinkAlbumFolder(activity, index, folder)
                    },
                    onSelectFolder = { folder ->
                        //Choose folder
                        view.updateLinkAlbumFolder(activity, index, folder)
                    }
                ).buildAndShow()

                //Feedback toast
                Toast.makeText(activity, R.string.settings_message_link_album_select, Toast.LENGTH_SHORT).show()
            }
        }
        val onChooseLinkMetadata = remember<(Int, Link) -> Unit> {
            { index, link ->
                //Check if album folder exists
                if (!link.albumFolder.exists()) {
                    //Feedback toast
                    Toast.makeText(activity, R.string.settings_error_link_add_first, Toast.LENGTH_SHORT).show()
                } else {
                    //Show select file dialog
                    FileExplorerDialog(
                        context = context,
                        fileExtension = "db",
                        onSelect = { file ->
                            //Choose file
                            view.updateLinkMetadataFile(index, file)
                        },
                        onCreate = { file ->
                            //Create file
                            try {
                                SQLiteDatabase.openOrCreateDatabase(file, null).close()
                                File(file.absolutePath + "-journal").delete()
                                true
                            } catch (_: Exception) {
                                false
                            }
                        }
                    ).buildAndShow()

                    //Feedback toast
                    Toast.makeText(activity, R.string.settings_message_link_metadata_select, Toast.LENGTH_SHORT).show()
                }
            }
        }

        //Navigation
        val navController = rememberNavController()

        //Layout
        NavHost(
            navController = navController,
            startDestination = SettingsRoutes.MAIN,
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(500)
                )
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(500)
                )
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(500)
                )
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(500)
                )
            }
        ) {
            composable(SettingsRoutes.MAIN) {
                SettingsMainLayout(
                    onCategoryClick = { route -> navController.navigate(route) }
                )
            }
            composable(SettingsRoutes.APP) {
                SettingsAppLayout(
                    uriHandler,
                    onCreateBackup,
                    onChooseBackupFile
                )
            }
            composable(SettingsRoutes.METADATA) {
                SettingsMetadataLayout(
                    activity,
                    onShowSearchInfo,
                    onShowLinksInfo,
                    onChooseLinkAlbum,
                    onChooseLinkMetadata
                )
            }
            composable(SettingsRoutes.HOME_SCREEN) {
                SettingsHomeScreenLayout()
            }
            composable(SettingsRoutes.ALBUM_SCREEN) {
                SettingsAlbumScreenLayout()
            }
            composable(SettingsRoutes.VIEWER_SCREEN) {
                SettingsViewerScreenLayout()
            }
            composable(SettingsRoutes.VIDEO_SCREEN) {
                SettingsVideoPlayerLayout()
            }
        }
    }

    @Composable
    private fun SettingsMainLayout(onCategoryClick: (String) -> Unit) {
        Layout(R.string.settings_title) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(it)
                    .padding(horizontal = 20.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            ) {
                //General
                item {
                    //Title
                    GroupTitle(R.string.settings_main_general_title)

                    //Items
                    Group {
                        GroupItems {
                            //App
                            GroupItem(
                                onClick = { onCategoryClick(SettingsRoutes.APP) }
                            )  {
                                SettingsItem(
                                    title = R.string.settings_main_general_app_title,
                                    description = R.string.settings_main_general_app_description
                                )
                            }

                            //Divider
                            GroupDivider()

                            //Metadata
                            GroupItem(
                                onClick = { onCategoryClick(SettingsRoutes.METADATA) }
                            )  {
                                SettingsItem(
                                    title = R.string.settings_main_general_metadata_title,
                                    description = R.string.settings_main_general_metadata_description
                                )
                            }
                        }
                    }
                }

                //Screens
                item {
                    //Title
                    GroupTitle(R.string.settings_main_screens_title)

                    //Items
                    Group {
                        GroupItems {
                            //Home screen
                            GroupItem(
                                onClick = { onCategoryClick(SettingsRoutes.HOME_SCREEN) }
                            )  {
                                SettingsItem(
                                    title = R.string.settings_main_screens_home_title,
                                    description = R.string.settings_main_screens_home_description
                                )
                            }

                            //Divider
                            GroupDivider()

                            //Album screen
                            GroupItem(
                                onClick = { onCategoryClick(SettingsRoutes.ALBUM_SCREEN) }
                            )  {
                                SettingsItem(
                                    title = R.string.settings_main_screens_album_title,
                                    description = R.string.settings_main_screens_album_description
                                )
                            }

                            //Divider
                            GroupDivider()

                            //Viewer screen
                            GroupItem(
                                onClick = { onCategoryClick(SettingsRoutes.VIEWER_SCREEN) }
                            )  {
                                SettingsItem(
                                    title = R.string.settings_main_screens_viewer_title,
                                    description = R.string.settings_main_screens_viewer_description
                                )
                            }

                            //Divider
                            GroupDivider()

                            //Video player
                            GroupItem(
                                onClick = { onCategoryClick(SettingsRoutes.VIDEO_SCREEN) }
                            ) {
                                SettingsItem(
                                    title = R.string.settings_main_screens_video_title,
                                    description = R.string.settings_main_screens_video_description
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun SettingsAppLayout(uriHandler: UriHandler, onCreateBackup: () -> Unit, onChooseBackupFile: () -> Unit) {
        Layout(R.string.settings_main_general_app_title) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(it)
                    .padding(horizontal = 20.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            ) {
                //Updates
                item {
                    Group {
                        //Title
                        GroupTitle(R.string.settings_app_update_title)

                        //Items
                        GroupItems {
                            //Check for updates
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_app_backup_check_title,
                                    description = R.string.settings_app_backup_check_description,
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.appCheckForUpdates,
                                        onCheckedChange = { isChecked ->
                                            view.updateCheckForUpdates(isChecked)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                //Backups
                item {
                    Group {
                        //Title
                        GroupTitle(R.string.settings_app_backup_title)

                        //Items
                        GroupItems {
                            //Create backup
                            GroupItem(
                                onClick = onCreateBackup
                            ) {
                                SettingsItem(
                                    title = R.string.settings_app_backup_create_title,
                                    description = R.string.settings_app_backup_create_description,
                                )
                            }

                            //Divider
                            GroupDivider()

                            //Recover backup
                            GroupItem(
                                onClick = onChooseBackupFile
                            ) {
                                SettingsItem(
                                    title = R.string.settings_app_backup_recover_title,
                                    description = R.string.settings_app_backup_recover_description,
                                )
                            }
                        }
                    }
                }

                //About
                item {
                    //Title
                    GroupTitle(R.string.settings_app_about_title)

                    //Items
                    Group {
                        GroupItems {
                            //Version
                            GroupItem {
                                SettingsItem(
                                    title = stringResource(R.string.settings_app_about_version_title),
                                    description = stringResource(
                                        R.string.settings_app_about_version_description,
                                        BuildConfig.VERSION_NAME
                                    )
                                )
                            }

                            //Divider
                            GroupDivider()

                            //Developer
                            GroupItem(
                                onClick = { uriHandler.openUri("https://botpa.vercel.app/") }
                            ) {
                                SettingsItem(
                                    title = R.string.settings_app_about_developer_title,
                                    description = R.string.settings_app_about_developer_description
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.icon_open),
                                        contentDescription = "Portfolio",
                                        contentScale = ContentScale.Fit,
                                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                                        modifier = Modifier
                                            .size(24.dp)
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Github
                            GroupItem(
                                onClick = { uriHandler.openUri("https://github.com/BOTPanzer/Coon-Gallery") }
                            ) {
                                SettingsItem(
                                    title = R.string.settings_app_about_repo_title,
                                    description = R.string.settings_app_about_repo_description
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.icon_open),
                                        contentDescription = "GitHub",
                                        contentScale = ContentScale.Fit,
                                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                                        modifier = Modifier
                                            .size(24.dp)
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Copyright
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_app_about_copyright_title,
                                    description = R.string.settings_app_about_copyright_description
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun SettingsMetadataLayout(activity: Activity, onShowSearchInfo: () -> Unit, onShowLinksInfo: () -> Unit, onChooseLinkAlbum: (Int) -> Unit, onChooseLinkMetadata: (Int, Link) -> Unit) {
        //Natural language model state
        val state by view.searchModelDownloadState.collectAsState(initial = DownloadState.Checking)

        //Layout
        Layout(R.string.settings_main_general_metadata_title) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(it)
                    .padding(horizontal = 20.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            ) {
                item {
                    //Metadata
                    Group {
                        //Title
                        GroupTitle(R.string.settings_metadata_management_title)

                        //Items
                        GroupItems {
                            //Automatic metadata modification
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_metadata_management_modification_title,
                                    description = R.string.settings_metadata_management_modification_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.libraryMetadataModification,
                                        onCheckedChange = { isChecked ->
                                            view.updateLibraryMetadataModification(isChecked)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    //Natural search
                    Group {
                        //Title
                        GroupTitle(R.string.settings_metadata_natural_title)

                        //Items
                        GroupItems {
                            //Info
                            GroupItem(
                                onClick = onShowSearchInfo
                            ) {
                                SettingsItem(
                                    title = R.string.settings_metadata_natural_info_title,
                                    description = R.string.settings_metadata_natural_info_description
                                )
                            }

                            //Divider
                            GroupDivider()

                            //Management
                            GroupItem {
                                SettingsItem(
                                    title = stringResource(R.string.settings_metadata_natural_manage_title),
                                    description = when (val s = state) {
                                        is DownloadState.Checking -> stringResource(R.string.settings_metadata_natural_manage_description_checking)
                                        is DownloadState.Missing -> stringResource(R.string.settings_metadata_natural_manage_description_missing)
                                        is DownloadState.Downloading -> stringResource(if (s.size <= 0L)
                                            R.string.settings_metadata_natural_manage_description_preparing
                                        else
                                            R.string.settings_metadata_natural_manage_description_downloading,
                                        s.size / 1000000L, s.progress)
                                        is DownloadState.Failed -> stringResource(R.string.settings_metadata_natural_manage_description_failed)
                                        is DownloadState.Downloaded -> stringResource(R.string.settings_metadata_natural_manage_description_ready)
                                    }
                                ) {
                                    if (state !is DownloadState.Checking) {
                                        SimpleButton(
                                            text = when (state) {
                                                is DownloadState.Downloaded -> R.string.settings_metadata_natural_manage_action_delete
                                                is DownloadState.Downloading -> R.string.settings_metadata_natural_manage_action_cancel
                                                else -> R.string.settings_metadata_natural_manage_action_download
                                            },
                                            onClick = {
                                                if (state is DownloadState.Downloaded || state is DownloadState.Downloading) {
                                                    //Delete
                                                    view.deleteSearchModel()
                                                } else {
                                                    //Download
                                                    view.downloadSearchModel()
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    //Links
                    Group {
                        //Title
                        GroupTitle(R.string.settings_metadata_links_title)

                        //Items
                        GroupItems {
                            //Info
                            GroupItem(
                                onClick = onShowLinksInfo
                            ) {
                                SettingsItem(
                                    title = R.string.settings_metadata_links_info_title,
                                    description = R.string.settings_metadata_links_info_description
                                )
                            }

                            //Divider
                            if (Link.links.isNotEmpty()) GroupDivider()

                            //Links
                            Link.links.forEachIndexed { index, link ->
                                //Add item
                                GroupItem {
                                    LinkItem(
                                        index = index,
                                        link = link,
                                        onChooseAlbum = onChooseLinkAlbum,
                                        onChooseMetadata = onChooseLinkMetadata,
                                        onMoveUp = { i -> view.moveLinkUp(i) },
                                        onDelete = { i -> view.removeLink(activity, i) },
                                        onMoveDown = { i -> view.moveLinkDown(i) }
                                    )
                                }

                                //Add divider between items
                                if (index < Link.links.size - 1) GroupDivider()
                            }
                        }

                        //Add link button
                        SimpleButton(
                            text = R.string.settings_metadata_links_add,
                            onClick = { view.addLink(activity) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun SettingsHomeScreenLayout() {
        Layout(R.string.settings_main_screens_home_title) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(it)
                    .padding(horizontal = 20.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            ) {
                //Banner
                item {
                    SettingsScreenBanner(R.drawable.settings_banner_home)
                }

                //Grid
                item {
                    Group {
                        //Title
                        GroupTitle(R.string.settings_home_grid_title)

                        //Items
                        GroupItems {
                            //Items per row
                            GroupItem {
                                SettingsItem(
                                    title = stringResource(
                                        R.string.settings_home_grid_row_title,
                                        view.homeItemsPerRow.toInt()
                                    ),
                                    description = stringResource(R.string.settings_home_grid_row_description)
                                ) {
                                    //Value
                                    Slider(
                                        value = view.homeItemsPerRow,
                                        onValueChange = { newValue ->
                                            view.homeItemsPerRow = newValue
                                        },
                                        onValueChangeFinished = { view.saveHomeItemsPerRow() },
                                        valueRange = HomeActivity.MIN_ITEMS_PER_ROW.toFloat()..HomeActivity.MAX_ITEMS_PER_ROW.toFloat(),
                                        steps = HomeActivity.MAX_ITEMS_PER_ROW - HomeActivity.MIN_ITEMS_PER_ROW - 1,
                                        modifier = Modifier
                                            .weight(0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun SettingsAlbumScreenLayout() {
        Layout(R.string.settings_main_screens_album_title) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(it)
                    .padding(horizontal = 20.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            ) {
                //Banner
                item {
                    SettingsScreenBanner(R.drawable.settings_banner_album)
                }

                //Grid
                item {
                    Group {
                        //Title
                        GroupTitle(R.string.settings_album_grid_title)

                        //Items
                        GroupItems {
                            //Items per row
                            GroupItem {
                                SettingsItem(
                                    title = stringResource(
                                        R.string.settings_album_grid_row_title,
                                        view.albumItemsPerRow.toInt()
                                    ),
                                    description = stringResource(R.string.settings_album_grid_row_description)
                                ) {
                                    //Value
                                    Slider(
                                        value = view.albumItemsPerRow,
                                        onValueChange = { newValue ->
                                            view.albumItemsPerRow = newValue
                                        },
                                        onValueChangeFinished = { view.saveAlbumItemsPerRow() },
                                        valueRange = AlbumActivity.MIN_ITEMS_PER_ROW.toFloat()..AlbumActivity.MAX_ITEMS_PER_ROW.toFloat(),
                                        steps = AlbumActivity.MAX_ITEMS_PER_ROW - AlbumActivity.MIN_ITEMS_PER_ROW - 1,
                                        modifier = Modifier
                                            .weight(0.5f)
                                    )
                                }
                            }
                        }
                    }
                }

                //Advanced
                item {
                    Group {
                        //Title
                        GroupTitle(R.string.settings_album_advanced_title)

                        //Items
                        GroupItems {
                            //Show missing metadata icon
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_album_advanced_metadata_title,
                                    description = R.string.settings_album_advanced_metadata_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.albumShowMissingMetadataIcon,
                                        onCheckedChange = { isChecked ->
                                            view.updateAlbumShowMissingMetadataIcon(isChecked)
                                        }
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Unselect on action
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_album_deselect_on_action_title,
                                    description = R.string.settings_album_deselect_on_action_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.albumDeselectOnAction,
                                        onCheckedChange = { isChecked ->
                                            view.updateAlbumDeselectOnAction(isChecked)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun SettingsViewerScreenLayout() {
        Layout(R.string.settings_main_screens_viewer_title) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(it)
                    .padding(horizontal = 20.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            ) {
                //Banner
                item {
                    SettingsScreenBanner(R.drawable.settings_banner_viewer)
                }

                //Shortcuts
                item {
                    Group {
                        //Title
                        GroupTitle(R.string.settings_viewer_shortcuts_title)

                        //Items
                        GroupItems {
                            //Info shortcut
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_viewer_shortcuts_properties_title,
                                    description = R.string.settings_viewer_shortcuts_properties_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.viewerShowInfo,
                                        onCheckedChange = { isChecked ->
                                            view.updateViewerShowInfo(isChecked)
                                        }
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Share shortcut
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_viewer_shortcuts_share_title,
                                    description = R.string.settings_viewer_shortcuts_share_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.viewerShowShare,
                                        onCheckedChange = { isChecked ->
                                            view.updateViewerShowShare(isChecked)
                                        }
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Edit shortcut
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_viewer_shortcuts_edit_title,
                                    description = R.string.settings_viewer_shortcuts_edit_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.viewerShowEdit,
                                        onCheckedChange = { isChecked ->
                                            view.updateViewerShowEdit(isChecked)
                                        }
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Favourite shortcut
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_viewer_shortcuts_favourite_title,
                                    description = R.string.settings_viewer_shortcuts_favourite_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.viewerShowFavourite,
                                        onCheckedChange = { isChecked ->
                                            view.updateViewerShowFavourite(isChecked)
                                        }
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Trash shortcut
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_viewer_shortcuts_trash_title,
                                    description = R.string.settings_viewer_shortcuts_trash_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.viewerShowTrash,
                                        onCheckedChange = { isChecked ->
                                            view.updateViewerShowTrash(isChecked)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun SettingsVideoPlayerLayout() {
        Layout(R.string.settings_main_screens_video_title) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(it)
                    .padding(horizontal = 20.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            ) {
                //Banner
                item {
                    SettingsScreenBanner(R.drawable.settings_banner_video)
                }

                //Player
                item {
                    Group {
                        //Title
                        GroupTitle(R.string.settings_video_player_title)

                        //Items
                        GroupItems {
                            //Skip backwards amount
                            GroupItem {
                                SettingsItem(
                                    title = stringResource(
                                        R.string.settings_video_player_skip_backwards_title,
                                        view.videoSkipBackwardsAmount.toLong()
                                    ),
                                    description = stringResource(R.string.settings_video_player_skip_backwards_description)
                                ) {
                                    //Value
                                    Slider(
                                        value = view.videoSkipBackwardsAmount,
                                        onValueChange = { newValue ->
                                            view.videoSkipBackwardsAmount = newValue
                                        },
                                        onValueChangeFinished = { view.saveVideoSkipBackwardsAmount() },
                                        valueRange = 5f..25f,
                                        steps = 3,
                                        modifier = Modifier
                                            .weight(0.5f)
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Skip forward amount
                            GroupItem {
                                SettingsItem(
                                    title = stringResource(
                                        R.string.settings_video_player_skip_forward_title,
                                        view.videoSkipForwardAmount.toLong()
                                    ),
                                    description = stringResource(R.string.settings_video_player_skip_forward_description)
                                ) {
                                    //Value
                                    Slider(
                                        value = view.videoSkipForwardAmount,
                                        onValueChange = { newValue ->
                                            view.videoSkipForwardAmount = newValue
                                        },
                                        onValueChangeFinished = { view.saveVideoSkipForwardAmount() },
                                        valueRange = 5f..25f,
                                        steps = 3,
                                        modifier = Modifier
                                            .weight(0.5f)
                                    )
                                }
                            }
                        }
                    }
                }

                //Advanced
                item {
                    Group {
                        //Title
                        GroupTitle(R.string.settings_video_advanced_title)

                        //Items
                        GroupItems {
                            //Use internal player
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_video_advanced_internal_player_title,
                                    description = R.string.settings_video_advanced_internal_player_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.videoUseInternalPlayer,
                                        onCheckedChange = { isChecked ->
                                            view.updateVideoUseInternalPlayer(isChecked)
                                        }
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Automatic PiP
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_video_advanced_automatic_pip_title,
                                    description = R.string.settings_video_advanced_automatic_pip_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.videoAutomaticPiP,
                                        onCheckedChange = { isChecked ->
                                            view.updateVideoAutomaticPiP(isChecked)
                                        }
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Ignore audio focus
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_video_advanced_focus_title,
                                    description = R.string.settings_video_advanced_focus_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.videoIgnoreAudioFocus,
                                        onCheckedChange = { isChecked ->
                                            view.updateVideoIgnoreAudioFocus(isChecked)
                                        }
                                    )
                                }
                            }

                            //Divider
                            GroupDivider()

                            //Show controller on start
                            GroupItem {
                                SettingsItem(
                                    title = R.string.settings_video_advanced_show_controls_title,
                                    description = R.string.settings_video_advanced_show_controls_description
                                ) {
                                    //Value
                                    Switch(
                                        checked = view.videoShowControlsOnStart,
                                        onCheckedChange = { isChecked ->
                                            view.updateVideoShowControlsOnStart(isChecked)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

}
