package io.github.aedev.flow.service

import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL

private const val MAX_ARTWORK_EDGE_PX = 512

/**
 * AAOS fork: serves the car media card's saved artwork read-only. AAOS only shows artwork given as a
 * local content:// (or android.resource://) URI, not web URLs or bitmaps (developer.android.com
 * "Display media artwork"). Only the single saved artwork file is ever returned.
 */
class FlowCarMediaArtworkProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor {
        val ctx = context ?: throw FileNotFoundException(uri.toString())
        val file = FlowCarMediaSession.artworkFileForProvider(ctx)
        if (!file.exists()) throw FileNotFoundException(uri.toString())
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String = "image/png"

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}

/** The picture at [url], shrunk to a card-sized bitmap; null when the server does not give it. */
internal fun downloadCarArtwork(url: String): Bitmap? {
    val connection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            instanceFollowRedirects = true
        }
    return try {
        if (connection.responseCode !in 200..299) return null
        val bytes = connection.inputStream.use { it.readBytes() }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_ARTWORK_EDGE_PX || bounds.outHeight / sampleSize > MAX_ARTWORK_EDGE_PX) {
            sampleSize *= 2
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sampleSize })
    } finally {
        connection.disconnect()
    }
}

/** content:// URI of the saved artwork; the path changes with the image so the car does not show a stale cached one. */
internal fun carArtworkUri(
    context: Context,
    file: File,
): Uri? {
    if (!file.exists()) return null
    return Uri
        .Builder()
        .scheme(ContentResolver.SCHEME_CONTENT)
        .authority(context.packageName + ".carmediaart")
        .appendPath("artwork-${file.lastModified()}.png")
        .build()
}
