package com.botpa.turbophotos.util

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.res.Resources
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.text.TextUtils
import android.text.format.DateFormat
import android.util.Log
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.webkit.MimeTypeMap
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.graphics.Insets
import androidx.core.graphics.scale
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isGone
import androidx.core.view.isVisible
import com.botpa.turbophotos.R
import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ArrayNode
import com.fasterxml.jackson.databind.node.ObjectNode
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.snackbar.Snackbar.SnackbarLayout
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.Reader
import java.io.Writer
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.text.Normalizer
import java.text.NumberFormat
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

object Orion {

    //Logging
    private const val LOGGING_TAG = "ORION"

    //Files: JSON
    val objectMapper = ObjectMapper()



      /*$$$$$                                /$$       /$$
     /$$__  $$                              | $$      | $$
    | $$  \__/ /$$$$$$$   /$$$$$$   /$$$$$$$| $$   /$$| $$$$$$$   /$$$$$$   /$$$$$$
    |  $$$$$$ | $$__  $$ |____  $$ /$$_____/| $$  /$$/| $$__  $$ |____  $$ /$$__  $$
     \____  $$| $$  \ $$  /$$$$$$$| $$      | $$$$$$/ | $$  \ $$  /$$$$$$$| $$  \__/
     /$$  \ $$| $$  | $$ /$$__  $$| $$      | $$_  $$ | $$  | $$ /$$__  $$| $$
    |  $$$$$$/| $$  | $$|  $$$$$$$|  $$$$$$$| $$ \  $$| $$$$$$$/|  $$$$$$$| $$
     \______/ |__/  |__/ \_______/ \_______/|__/  \__/|_______/  \_______/|_*/

    val snackDuration: Int get() = 3000
    val snackDurationLong: Int get() = 6000

    @JvmOverloads
    fun snack(activity: Activity, message: String, button: String = "ok", runnable: Runnable? = null, duration: Int = snackDuration) {
        //Create base
        val snack: Snackbar = snackCreateBase(activity)

        //Inflate layout
        val snackLayout = (LayoutInflater.from(activity)).inflate(R.layout.snackbar_one, null)

        //Update text
        val snackText = snackLayout.findViewById<TextView>(R.id.snackText)
        snackText.text = message

        //Update button
        val snackButton = snackLayout.findViewById<TextView>(R.id.snackOne)
        snackButton.text = button.uppercase(Locale.getDefault())
        snackButton.setOnClickListener { view: View ->
            runnable?.run()
            snack.dismiss()
        }

        //Animate progress
        val snackProgress = snackLayout.findViewById<ProgressBar>(R.id.snackProgress)
        object : CountDownTimer(duration.toLong(), 16L) {
            override fun onTick(millisUntilFinished: Long) {
                val progress = ((millisUntilFinished.toFloat() / duration.toFloat()) * 1000).toInt()
                snackProgress.progress = progress
            }
            override fun onFinish() {
                snackProgress.progress = 0
                snack.dismiss()
            }
        }.start()

        //Show snack
        snackShow(snack, snackLayout)
    }

    fun snack(activity: Activity, message: Int, button: String = "ok", runnable: Runnable? = null, duration: Int = snackDuration) {
        snack(activity, activity.getString(message), button, runnable, duration)
    }

    @JvmOverloads
    fun snackTwo(activity: Activity, message: String, cancel: String, confirm: String, runnable: Runnable, duration: Int = snackDuration) {
        //Create base
        val snack: Snackbar = snackCreateBase(activity)

        //Inflate layout
        val snackLayout = (LayoutInflater.from(activity)).inflate(R.layout.snackbar_two, null)

        //Update text
        val snackText = snackLayout.findViewById<TextView>(R.id.snackText)
        snackText.text = message

        //Update button 1
        val snackButton1 = snackLayout.findViewById<TextView>(R.id.snackOne)
        snackButton1.text = cancel.uppercase(Locale.getDefault())
        snackButton1.setOnClickListener { view: View -> snack.dismiss() }

        //Update button 2
        val snackButton2 = snackLayout.findViewById<TextView>(R.id.snackTwo)
        snackButton2.text = confirm.uppercase(Locale.getDefault())
        snackButton2.setOnClickListener { view: View ->
            runnable.run()
            snack.dismiss()
        }

        //Animate progress
        val snackProgress = snackLayout.findViewById<ProgressBar>(R.id.snackProgress)
        object : CountDownTimer(duration.toLong(), 16L) {
            override fun onTick(millisUntilFinished: Long) {
                val progress = ((millisUntilFinished.toFloat() / duration.toFloat()) * 1000).toInt()
                snackProgress.progress = progress
            }
            override fun onFinish() {
                snackProgress.progress = 0
                snack.dismiss()
            }
        }.start()

        //Show snack
        snackShow(snack, snackLayout)
    }

    @JvmOverloads
    fun snackTwo(activity: Activity, message: String, button1: String, runnable1: Runnable, button2: String, runnable2: Runnable, duration: Int = snackDuration) {
        //Create base
        val snack: Snackbar = snackCreateBase(activity)

        //Inflate layout
        val snackLayout = (LayoutInflater.from(activity)).inflate(R.layout.snackbar_two, null)

        //Update Text
        val snackText = snackLayout.findViewById<TextView>(R.id.snackText)
        snackText.text = message

        //Update button 1
        val snackButton1 = snackLayout.findViewById<TextView>(R.id.snackOne)
        snackButton1.text = button1.uppercase(Locale.getDefault())
        snackButton1.setOnClickListener { view: View ->
            runnable1.run()
            snack.dismiss()
        }

        //Update button 2
        val snackButton2 = snackLayout.findViewById<TextView>(R.id.snackTwo)
        snackButton2.text = button2.uppercase(Locale.getDefault())
        snackButton2.setOnClickListener { view: View ->
            runnable2.run()
            snack.dismiss()
        }

        //Animate progress
        val snackProgress = snackLayout.findViewById<ProgressBar>(R.id.snackProgress)
        object : CountDownTimer(duration.toLong(), 16L) {
            override fun onTick(millisUntilFinished: Long) {
                val progress = ((millisUntilFinished.toFloat() / duration.toFloat()) * 1000).toInt()
                snackProgress.progress = progress
            }
            override fun onFinish() {
                snackProgress.progress = 0
                snack.dismiss()
            }
        }.start()

        //Show snack
        snackShow(snack, snackLayout)
    }

    private fun snackCreateBase(activity: Activity): Snackbar {
        //Create snack
        val root: View = activity.window.decorView.findViewById(android.R.id.content)
        val snack: Snackbar = Snackbar.make(root, "", Snackbar.LENGTH_INDEFINITE)
        snack.animationMode = BaseTransientBottomBar.ANIMATION_MODE_SLIDE
        return snack
    }

    private fun snackShow(snack: Snackbar, layout: View) {
        //Update style
        @SuppressLint("RestrictedApi") val root = snack.getView() as SnackbarLayout
        root.setPadding(0, 0, 0, 0)
        root.setBackgroundColor(0x00000000)

        //Show snack
        val layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        root.addView(layout, layoutParams)
        snack.show()
    }



      /*$$$$$            /$$                           /$$     /$$
     /$$__  $$          |__/                          | $$    |__/
    | $$  \ $$ /$$$$$$$  /$$ /$$$$$$/$$$$   /$$$$$$  /$$$$$$   /$$  /$$$$$$  /$$$$$$$   /$$$$$$$
    | $$$$$$$$| $$__  $$| $$| $$_  $$_  $$ |____  $$|_  $$_/  | $$ /$$__  $$| $$__  $$ /$$_____/
    | $$__  $$| $$  \ $$| $$| $$ \ $$ \ $$  /$$$$$$$  | $$    | $$| $$  \ $$| $$  \ $$|  $$$$$$
    | $$  | $$| $$  | $$| $$| $$ | $$ | $$ /$$__  $$  | $$ /$$| $$| $$  | $$| $$  | $$ \____  $$
    | $$  | $$| $$  | $$| $$| $$ | $$ | $$|  $$$$$$$  |  $$$$/| $$|  $$$$$$/| $$  | $$ /$$$$$$$/
    |__/  |__/|__/  |__/|__/|__/ |__/ |__/ \_______/   \___/  |__/ \______/ |__/  |__/|______*/

    const val DEFAULT_ANIMATION_DURATION: Int = 150

    //Visibility
    @JvmOverloads
    fun animateHide(view: View, duration: Int = DEFAULT_ANIMATION_DURATION, onFinish: (() -> Unit)? = null) {
        //Already gone
        if (view.isGone) return

        //Animate
        view.alpha = 1.0f
        view.animate()
            .alpha(0.0f)
            .setDuration(duration.toLong())
            .withEndAction {
                view.visibility = View.GONE
                onFinish?.invoke()
            }
            .start()
    }

    fun animateHide(view: View, onFinish: (() -> Unit)? = null) {
        animateHide(view, DEFAULT_ANIMATION_DURATION, onFinish)
    }

    @JvmOverloads
    fun animateShow(view: View, duration: Int = DEFAULT_ANIMATION_DURATION, onFinish: (() -> Unit)? = null) {
        //Already visible
        if (view.isVisible && view.alpha == 1.0f) return

        //Animate
        view.alpha = 0.0f
        view.animate()
            .alpha(1.0f)
            .setDuration(duration.toLong())
            .withStartAction {
                view.visibility = View.VISIBLE
            }
            .withEndAction {
                onFinish?.invoke()
            }
            .start()
    }

    fun animateShow(view: View, onFinish: (() -> Unit)? = null) {
        animateShow(view, DEFAULT_ANIMATION_DURATION, onFinish)
    }

    //Position
    @JvmOverloads
    fun animateMoveX(view: View, destination: Float, duration: Int = DEFAULT_ANIMATION_DURATION, onFinish: (() -> Unit)? = null) {
        //Animate
        view.animate()
            .translationX(destination)
            .setDuration(duration.toLong())
            .withEndAction {
                onFinish?.invoke()
            }
            .start()
    }

    fun animateMoveX(view: View, destination: Float, onFinish: (() -> Unit)? = null) {
        animateMoveX(view, destination, DEFAULT_ANIMATION_DURATION, onFinish)
    }

    @JvmOverloads
    fun animateMoveY(view: View, destination: Float, duration: Int = DEFAULT_ANIMATION_DURATION, onFinish: (() -> Unit)? = null) {
        //Animate
        view.animate()
            .translationY(destination)
            .setDuration(duration.toLong())
            .withEndAction {
                onFinish?.invoke()
            }
            .start()
    }

    fun animateMoveY(view: View, destination: Float, onFinish: (() -> Unit)? = null) {
        animateMoveY(view, destination, DEFAULT_ANIMATION_DURATION, onFinish)
    }



     /*$$$$$                                 /$$
    |_  $$_/                                | $$
      | $$   /$$$$$$$   /$$$$$$$  /$$$$$$  /$$$$$$   /$$$$$$$
      | $$  | $$__  $$ /$$_____/ /$$__  $$|_  $$_/  /$$_____/
      | $$  | $$  \ $$|  $$$$$$ | $$$$$$$$  | $$   |  $$$$$$
      | $$  | $$  | $$ \____  $$| $$_____/  | $$ /$$\____  $$
     /$$$$$$| $$  | $$ /$$$$$$$/|  $$$$$$$  |  $$$$//$$$$$$$/
    |______/|__/  |__/|_______/  \_______/   \___/ |______*/

    fun interface OnInsetsChanged {
        fun run(view: View, insets: Insets, percent: Float)
    }

    val onInsetsChangedDefault: OnInsetsChanged = OnInsetsChanged { view: View, insets: Insets, duration: Float ->
        view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
    }

    @JvmOverloads
    fun addInsetsChangedListener(view: View, types: IntArray, duration: Float = 0f, onInsetsChanged: OnInsetsChanged = onInsetsChangedDefault) {
        //No types
        if (types.isEmpty()) return

        //Add listener
        ViewCompat.setOnApplyWindowInsetsListener(view) { view: View, windowInsets: WindowInsetsCompat ->
            //Get insets
            var insets = Insets.of(0, 0, 0, 0)
            for (type in types) insets = Insets.add(insets, windowInsets.getInsets(type)) //WindowInsetsCompat.Type.systemBars()

            //Check if should animate
            if (duration <= 0) {
                //No animation -> Run on insets changed as if it finished
                onInsetsChanged.run(view, insets, 1.0f)
            } else {
                //Calculate start & end values
                val leftStart = view.paddingLeft.toFloat()
                val leftEnd = insets.left.toFloat()
                val topStart = view.paddingTop.toFloat()
                val topEnd = insets.top.toFloat()
                val rightStart = view.paddingRight.toFloat()
                val rightEnd = insets.right.toFloat()
                val botStart = view.paddingBottom.toFloat()
                val botEnd = insets.bottom.toFloat()

                //Animate
                val animator = ValueAnimator.ofFloat(0f, 1f)
                animator.duration = duration.toLong()
                animator.addUpdateListener { animation: ValueAnimator ->
                    //Calculate animation percent
                    val percent = animation.animatedFraction

                    //Run on insets changed
                    onInsetsChanged.run(
                        view,
                        Insets.of(
                            lerp(leftStart, leftEnd, percent).toInt(),
                            lerp(topStart, topEnd, percent).toInt(),
                            lerp(rightStart, rightEnd, percent).toInt(),
                            lerp(botStart, botEnd, percent).toInt()
                        ),
                        percent
                    )
                }
                animator.start()
            }
            windowInsets
        }
    }

    fun addInsetsChangedListener(view: View, types: IntArray, onInsetsChanged: OnInsetsChanged) {
        addInsetsChangedListener(view, types, 0f, onInsetsChanged)
    }



      /*$$$$$            /$$
     /$$__  $$          | $$
    | $$  \__/  /$$$$$$ | $$  /$$$$$$   /$$$$$$   /$$$$$$$
    | $$       /$$__  $$| $$ /$$__  $$ /$$__  $$ /$$_____/
    | $$      | $$  \ $$| $$| $$  \ $$| $$  \__/|  $$$$$$
    | $$    $$| $$  | $$| $$| $$  | $$| $$       \____  $$
    |  $$$$$$/|  $$$$$$/| $$|  $$$$$$/| $$       /$$$$$$$/
     \______/  \______/ |__/ \______/ |__/      |______*/

    fun getColorFromAttribute(context: Context, attr: Int): Int {
        val typedValue = TypedValue()
        context.theme.resolveAttribute(attr, typedValue, true)
        return typedValue.data
    }

    fun lightenColor(color: Int, fraction: Double): Int {
        val red = lightenColorValue(Color.red(color), fraction)
        val green = lightenColorValue(Color.green(color), fraction)
        val blue = lightenColorValue(Color.blue(color), fraction)
        return Color.argb(Color.alpha(color), red, green, blue)
    }

    fun darkenColor(color: Int, fraction: Double): Int {
        val red = darkenColorValue(Color.red(color), fraction)
        val green = darkenColorValue(Color.green(color), fraction)
        val blue = darkenColorValue(Color.blue(color), fraction)
        return Color.argb(Color.alpha(color), red, green, blue)
    }

    private fun darkenColorValue(color: Int, fraction: Double): Int {
        return max(color - (color * fraction), 0.0).toInt()
    }

    private fun lightenColorValue(color: Int, fraction: Double): Int {
        return min(color + (color * fraction), 255.0).toInt()
    }



     /*$$$$$$$ /$$ /$$
    | $$_____/|__/| $$
    | $$       /$$| $$  /$$$$$$   /$$$$$$$
    | $$$$$   | $$| $$ /$$__  $$ /$$_____/
    | $$__/   | $$| $$| $$$$$$$$|  $$$$$$
    | $$      | $$| $$| $$_____/ \____  $$
    | $$      | $$| $$|  $$$$$$$ /$$$$$$$/
    |__/      |__/|__/ \_______/|______*/

    fun listFolders(parent: File): MutableList<File> {
        //Create folders list
        val folders: MutableList<File> = ArrayList()

        //Get temp items array
        val temp = parent.listFiles() ?: return folders

        //Add folders to list
        for (file in temp) if (file.isDirectory) folders.add(file)
        return folders
    }

    fun listFiles(parent: File): MutableList<File> {
        //Create files list
        val files: MutableList<File> = ArrayList()

        //Get temp items array
        val temp = parent.listFiles() ?: return files

        //Add files to list
        for (file in temp) if (file.isFile) files.add(file)
        return files
    }

    fun listFilesAndFolders(parent: File): MutableList<File> {
        //Create files list
        val files: MutableList<File> = ArrayList()

        //Get temp items array
        val temp = parent.listFiles() ?: return files

        //Add files to list
        files.addAll(listOf<File>(*temp))
        return files
    }

    fun getExtension(path: String): String {
        val dotIndex = path.lastIndexOf(".")
        return if (dotIndex == -1) "" else path.substring(dotIndex + 1)
    }

    fun readFile(file: File): String {
        val path = file.toPath()
        var reader: Reader? = null

        val sb = StringBuilder()

        try {
            reader = BufferedReader(InputStreamReader(Files.newInputStream(path), StandardCharsets.UTF_8))
            val buff = CharArray(1024)
            var length: Int
            while ((reader.read(buff).also { length = it }) > 0) {
                sb.append(String(buff, 0, length))
            }
        } catch (e: IOException) {
            val message = e.message
            if (message != null) Log.e(LOGGING_TAG, "Failed to read file: $message")
        } finally {
            try {
                reader?.close()
            } catch (e: Exception) {
                val message = e.message
                if (message != null) Log.e(LOGGING_TAG, "Failed to read file: $message")
            }
        }

        return sb.toString()
    }

    fun writeFile(file: File, data: String): Boolean {
        var writer: Writer? = null
        var success = true

        try {
            writer = BufferedWriter(OutputStreamWriter(Files.newOutputStream(file.toPath()), StandardCharsets.UTF_8))
            writer.write(data)
        } catch (e: IOException) {
            val message = e.message
            if (message != null) Log.e(LOGGING_TAG, "Failed to write file: $message")
            success = false
        } finally {
            try {
                writer?.close()
            } catch (e: Exception) {
                val message = e.message
                if (message != null) Log.e(LOGGING_TAG, "Failed to write file: $message")
            }
        }

        return success
    }

    fun emptyFolder(directory: File, deleteSelf: Boolean): Boolean {
        //Invalid folder
        if (!directory.exists() || !directory.isDirectory) return false

        //List folder files
        val files = directory.listFiles() ?: return true
        if (files.size == 0) return true

        //Empty folder
        var allDeleted = true
        for (file in files) {
            if (file.isDirectory) {
                //Delete folder
                if (!emptyFolder(file, true)) allDeleted = false
            } else {
                //Delete file
                if (!file.delete()) allDeleted = false
            }
        }

        //Delete self
        if (deleteSelf && !directory.delete()) allDeleted = false

        //Return success
        return allDeleted
    }

    fun cloneFile(context: Context, sourceFile: File, destFile: File): Boolean {
        try {
            //Get parent
            val parent = destFile.parentFile ?: return false

            //Create parent folder
            if (!parent.exists() && !parent.mkdirs()) {
                Log.e(LOGGING_TAG, "Failed to create folder: $parent.absolutePath")
                return false
            }

            //Copy file
            Files.copy(sourceFile.toPath(), destFile.toPath(), StandardCopyOption.COPY_ATTRIBUTES)
            scanFile(context, destFile)
            return true
        } catch (_: IOException) {
            return false
        }
    }

    fun scanFile(context: Context?, file: File) {
        MediaScannerConnection.scanFile(context, arrayOf<String>(file.absolutePath), null, null)
    }

    //Files: JSON
    val emptyJson: ObjectNode get() = objectMapper.createObjectNode()

    val emptyJsonArray: ArrayNode get() = objectMapper.createArrayNode()

    fun writeJson(file: File, json: ObjectNode): Boolean {
        return writeFile(file, json.toString())
    }

    fun writeJsonPretty(file: File, json: ObjectNode): Boolean {
        return writeFile(file, json.toPrettyString())
    }

    fun loadJson(file: File): ObjectNode {
        //Check if file exists and has content before trying to parse
        if (!file.exists() || file.length() == 0L) return objectMapper.createObjectNode()

        //Parse value
        return try {
            //Get root node
            val rootNode = objectMapper.readTree(file)

            //Check if it's a valid json object
            if (rootNode != null && rootNode.isObject) {
                //Cast and return
                rootNode as ObjectNode
            } else {
                //Not an object -> Return empty
                objectMapper.createObjectNode()
            }
        } catch (_: IOException) {
            //Return empty on error
            objectMapper.createObjectNode()
        }
    }

    fun loadJson(json: String): ObjectNode {
        //Basic check for null or empty string
        if (json.trim { it <= ' ' }.isEmpty()) return objectMapper.createObjectNode()

        //Parse value
        return try {
            //Get root node
            val rootNode = objectMapper.readTree(json)

            //Check if it's a valid json object
            if (rootNode != null && rootNode.isObject) {
                //Cast and return
                rootNode as ObjectNode
            } else {
                //Not an object -> Return empty
                objectMapper.createObjectNode()
            }
        } catch (_: JsonProcessingException) {
            //Return empty on error
            objectMapper.createObjectNode()
        }
    }

    fun loadStringList(json: String): List<String> {
        //Basic check for null or empty string
        if (json.trim { it <= ' ' }.isEmpty()) return emptyList()

        //Parse value
        return try {
            //Get root node
            val rootNode = objectMapper.readTree(json)

            //Check if it's a valid json object
            if (rootNode != null && rootNode.isArray) {
                //Cast and return
                rootNode.map { it.asText() }
            } else {
                //Not an object -> Return empty
                emptyList()
            }
        } catch (_: JsonProcessingException) {
            //Return empty on error
            emptyList()
        }
    }

    fun arrayToJson(array: Array<String>): ArrayNode {
        val jsonArray = objectMapper.createArrayNode()
        for (obj in array) jsonArray.add(obj)
        return jsonArray
    }

    //Files: directories
    val externalStorageDir: String get() = "${Environment.getExternalStorageDirectory().absolutePath}/"

    //Files: URIs
    fun getFileUriFromFilePath(context: Context, filePath: String): Uri? {
        //Build query args
        val queryArgs = Bundle()
        queryArgs.putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "${MediaStore.Files.FileColumns.DATA} =? ")
        queryArgs.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf<String?>(filePath))
        queryArgs.putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)

        //Create cursor
        try {
            context.contentResolver.query(
                MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL),
                arrayOf(MediaStore.Files.FileColumns._ID),
                queryArgs,
                null
            ).use { cursor ->
                //Search
                if (cursor != null && cursor.moveToFirst()) {
                    val id = cursor.getInt(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                    return Uri.withAppendedPath(MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL), id.toString())
                }
            }
        } catch (e: Exception) {
            //Error
            Log.e(LOGGING_TAG, "Failed to get file uri from file path: ${e.message}")
        }

        //Failed
        return null
    }

    fun getMediaUriFromFilePath(context: Context, filePath: String): Uri? {
        //Ger mime type
        val extension = getExtension(filePath)
        val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "*/*"

        //Determine if the file is an image or video to select the correct table
        val contentUri: Uri
        if (mimeType.startsWith("video")) {
            contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        //Build query args
        val queryArgs = Bundle()
        queryArgs.putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "${MediaStore.Files.FileColumns.DATA} =? ")
        queryArgs.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf(filePath))
        queryArgs.putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)

        //Create cursor
        try {
            context.contentResolver.query(
                contentUri,
                arrayOf(MediaStore.MediaColumns._ID),
                queryArgs,
                null
            ).use { cursor ->
                //Search
                if (cursor != null && cursor.moveToFirst()) {
                    val id = cursor.getInt(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                    return Uri.withAppendedPath(contentUri, id.toString())
                }
            }
        } catch (e: Exception) {
            //Error
            Log.e(LOGGING_TAG, "Failed to media get uri from file path: ${e.message}")
        }

        //Failed
        return null
    }

    fun getFilePathFromMediaUri(context: Context, uri: Uri): String? {
        //Build query args
        val queryArgs = Bundle()
        queryArgs.putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)

        //Data column (file path)
        val column = MediaStore.MediaColumns.DATA

        //Create cursor
        try {
            context.contentResolver.query(
                uri,
                arrayOf(column),
                queryArgs,
                null
            ).use { cursor ->
                //Search
                if (cursor != null && cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndexOrThrow(column)
                    return cursor.getString(columnIndex)
                }
            }
        } catch (e: Exception) {
            //Error
            Log.e(LOGGING_TAG, "Failed to get file path from media uri: ${e.message}")
        }

        //Failed
        return null
    }

    fun getFilePathFromDocumentProviderUri(context: Context, uri: Uri): String? {
        //Path
        var path: String? = null

        //IDK, I copied this lol
        if (DocumentsContract.isDocumentUri(context, uri)) {
            if (isExternalStorageDocument(uri)) {
                //External storage document
                val docId = DocumentsContract.getDocumentId(uri)
                val split: Array<String> = docId.split(":".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
                val type = split[0]

                if ("primary".equals(type, ignoreCase = true)) {
                    path = "${externalStorageDir}${split[1]}"
                }
            } else if (isDownloadsDocument(uri)) {
                //Downloads document
                val id = DocumentsContract.getDocumentId(uri)

                if (!TextUtils.isEmpty(id) && id.startsWith("raw:")) {
                    return id.replaceFirst("raw:".toRegex(), "")
                }

                if (id.startsWith("msf:")) {
                    val split: Array<String> = id.split(":".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
                    val selection = "_id=?"
                    val selectionArgs = arrayOf(split[1])

                    path = getDataColumn(
                        context,
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        selection,
                        selectionArgs
                    )
                } else {
                    val contentUri = ContentUris.withAppendedId("content://downloads/public_downloads".toUri(), id.toLong())

                    path = getDataColumn(context, contentUri, null, null)
                }
            } else if (isMediaDocument(uri)) {
                //Media document
                val docId = DocumentsContract.getDocumentId(uri)
                val split: Array<String> = docId.split(":".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
                val type = split[0]

                var contentUri: Uri? = null
                if ("image" == type) {
                    contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                } else if ("video" == type) {
                    contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                } else if ("audio" == type) {
                    contentUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                }
                val selection = "${MediaStore.Audio.Media._ID} =?"
                val selectionArgs = arrayOf(split[1])

                path = getDataColumn(context, contentUri!!, selection, selectionArgs)
            }
        } else if (ContentResolver.SCHEME_CONTENT.equals(uri.scheme, ignoreCase = true)) {
            path = getDataColumn(context, uri, null, null)
        } else if (ContentResolver.SCHEME_FILE.equals(uri.scheme, ignoreCase = true)) {
            path = uri.path
        }

        //Decode path
        if (path != null) {
            return try {
                URLDecoder.decode(path, "UTF-8")
            } catch (_: Exception) {
                null
            }
        }

        //Didn't work
        path = uri.path
        if (path!!.contains(":")) return externalStorageDir + path.substring(path.indexOf(":") + 1)

        //All failed
        return null
    }

    private fun getDataColumn(context: Context, uri: Uri, selection: String?, selectionArgs: Array<String>?): String? {
        var cursor: Cursor? = null

        val column = MediaStore.Images.Media.DATA
        val projection = arrayOf(column)

        try {
            cursor = context.contentResolver.query(uri, projection, selection, selectionArgs, null)
            if (cursor != null && cursor.moveToFirst()) {
                val columnIndex = cursor.getColumnIndexOrThrow(column)
                return cursor.getString(columnIndex)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            cursor?.close()
        }
        return null
    }

    private fun isExternalStorageDocument(uri: Uri): Boolean {
        return "com.android.externalstorage.documents" == uri.authority
    }

    private fun isDownloadsDocument(uri: Uri): Boolean {
        return "com.android.providers.downloads.documents" == uri.authority
    }

    private fun isMediaDocument(uri: Uri): Boolean {
        return "com.android.providers.media.documents" == uri.authority
    }

    //Files: bitmaps
    private fun saveBitmap(dest: String, bitmap: Bitmap) {
        var out: FileOutputStream? = null
        try {
            out = FileOutputStream(dest)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                out?.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }

    fun getScaledBitmap(path: String, max: Int): Bitmap {
        val src = BitmapFactory.decodeFile(path)

        var width = src.width
        var height = src.height
        var rate: Float

        if (width > height) {
            rate = max / width.toFloat()
            height = (height * rate).toInt()
            width = max
        } else {
            rate = max / height.toFloat()
            width = (width * rate).toInt()
            height = max
        }

        return src.scale(width, height)
    }

    fun decodeSampleBitmapFromPath(path: String?, reqWidth: Int, reqHeight: Int): Bitmap? {
        val options = BitmapFactory.Options()
        options.inJustDecodeBounds = true
        BitmapFactory.decodeFile(path, options)

        //Calculate in sample size
        var inSampleSize = 1
        val width = options.outWidth
        val height = options.outHeight
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2

            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        options.inSampleSize = inSampleSize

        options.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(path, options)
    }



      /*$$$$$    /$$     /$$
     /$$__  $$  | $$    | $$
    | $$  \ $$ /$$$$$$  | $$$$$$$   /$$$$$$   /$$$$$$
    | $$  | $$|_  $$_/  | $$__  $$ /$$__  $$ /$$__  $$
    | $$  | $$  | $$    | $$  \ $$| $$$$$$$$| $$  \__/
    | $$  | $$  | $$ /$$| $$  | $$| $$_____/| $$
    |  $$$$$$/  |  $$$$/| $$  | $$|  $$$$$$$| $$
     \______/    \___/  |__/  |__/ \_______/|_*/

    //Math
    fun lerp(a: Float, b: Float, t: Float): Float {
        return a * (1 - t) + b * t
    }

    val Int.dpToPx: Int get() = (this * Resources.getSystem().displayMetrics.density).toInt()
    val Int.pxToDp: Int get() = (this / Resources.getSystem().displayMetrics.density).toInt()

    //Keyboard
    fun hideKeyboard(activity: Activity) {
        val imm = activity.getSystemService(Activity.INPUT_METHOD_SERVICE) as InputMethodManager
        val view = activity.currentFocus ?: View(activity)
        imm.hideSoftInputFromWindow(view.windowToken, 0)
    }

    fun showKeyboard(activity: Activity) {
        val imm = activity.getSystemService(Activity.INPUT_METHOD_SERVICE) as InputMethodManager
        val view = activity.currentFocus ?: View(activity)
        imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
    }

    //Focus
    fun clearFocus(activity: Activity) {
        activity.currentFocus?.clearFocus()
    }

    //Clipboard
    fun copyToClip(context: Context, string: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("", string)
        clipboard.setPrimaryClip(clip)
    }

    //System UI
    fun toggleSystemUI(activity: Activity, show: Boolean) {
        //Get controller
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)

        //Toggle system UI
        if (show) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    //Lists
    fun <T> MutableSet<T>.set(element: T, isPresent: Boolean): Boolean = if (isPresent) add(element) else remove(element)

    //Text
    private val REGEX_MARKS = Regex("\\p{M}")
    private val REGEX_NON_ALPHANUMERIC = Regex("[^a-z0-9]+")

    fun normalizeText(text: String): String {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(REGEX_MARKS, "")
            .lowercase()
    }

    fun tokenizeText(text: String): List<String> {
        return normalizeText(text)
            .split(REGEX_NON_ALPHANUMERIC)
            .filter { it.isNotEmpty() }
    }

    fun String.compareToAlphanumeric(other: String, ignoreCase: Boolean = true): Int {
        var i = 0
        var j = 0
        val len1 = this.length
        val len2 = other.length

        while (i < len1 && j < len2) {
            val c1 = this[i]
            val c2 = other[j]

            if (c1.isDigit() && c2.isDigit()) {
                //Skip leading zeros
                var iStart = i
                while (iStart < len1 && this[iStart] == '0') iStart++

                var jStart = j
                while (jStart < len2 && other[jStart] == '0') jStart++

                //Find end of digit sequences
                var iEnd = iStart
                while (iEnd < len1 && this[iEnd].isDigit()) iEnd++

                var jEnd = jStart
                while (jEnd < len2 && other[jEnd].isDigit()) jEnd++

                val digLen1 = iEnd - iStart
                val digLen2 = jEnd - jStart

                //The longer digit sequence is numerically larger
                if (digLen1 != digLen2) return digLen1 - digLen2

                //Equal length: compare digit by digit
                var p1 = iStart
                var p2 = jStart
                while (p1 < iEnd) {
                    if (this[p1] != other[p2]) {
                        return this[p1] - other[p2]
                    }
                    p1++
                    p2++
                }

                //Same numeric value: resolve tie by number of leading zeros (fewer zeros comes first)
                val zeroDiff = (iStart - i) - (jStart - j)
                if (zeroDiff != 0) return zeroDiff

                i = iEnd
                j = jEnd
            } else {
                val cmp = if (ignoreCase) {
                    c1.lowercaseChar().compareTo(c2.lowercaseChar())
                } else {
                    c1.compareTo(c2)
                }
                if (cmp != 0) return cmp
                i++
                j++
            }
        }

        return len1 - len2
    }

    fun formatDate(context: Context, date: Date, locale: Locale = Locale.getDefault()): String {
        //Prepare pattern
        val datePattern = DateFormat.getBestDateTimePattern(locale, "EEEyMMMd")
        val dateFormatter = DateTimeFormatter.ofPattern(datePattern, locale).withZone(ZoneId.systemDefault())

        //Format date
        val instant = date.toInstant()
        return dateFormatter.format(instant)
    }

    fun formatDateAndTime(context: Context, date: Date, locale: Locale = Locale.getDefault()): String {
        //Prepare pattern
        val datePattern = DateFormat.getBestDateTimePattern(locale, "EEEyMMMd")
        val timePattern = DateFormat.getBestDateTimePattern(locale, if (DateFormat.is24HourFormat(context)) "HHmmss" else "hhmmss a")
        val dateFormatter = DateTimeFormatter.ofPattern(datePattern, locale).withZone(ZoneId.systemDefault())
        val timeFormatter = DateTimeFormatter.ofPattern(timePattern, locale).withZone(ZoneId.systemDefault())

        //Format date
        val instant = date.toInstant()
        return "${dateFormatter.format(instant)} · ${timeFormatter.format(instant)}"
    }

    fun formatSize(size: Long, locale: Locale = Locale.getDefault()): String {
        //Prepare pattern
        val sizeFormatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }

        //Format Size
        val fixedSize = round(size.toFloat() / 10) / 100
        return if (size > 1000) "${sizeFormatter.format(fixedSize / 1000)} MB" else "${sizeFormatter.format(fixedSize)} KB"
    }

}
