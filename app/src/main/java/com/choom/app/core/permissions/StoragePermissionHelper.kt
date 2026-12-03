package com.choom.app.core.permissions

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import com.choom.app.core.model.SourceAvailability
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Encapsulates OS-versioned audio storage permission mapping and SAF persisted grant checks.
 * Never requests MANAGE_EXTERNAL_STORAGE.
 */
@Singleton
class StoragePermissionHelper @Inject constructor() {

    fun requiredAudioPermissions(sdkInt: Int = Build.VERSION.SDK_INT): List<String> =
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    fun hasMediaStoreAudioPermission(
        context: Context,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean = requiredAudioPermissions(sdkInt).all { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun hasNotificationPermission(
        context: Context,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean = if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    fun takePersistableTreePermission(
        contentResolver: ContentResolver,
        treeUri: Uri,
        includeWrite: Boolean = false
    ): Result<Unit> = runCatching {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            if (includeWrite) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0
        contentResolver.takePersistableUriPermission(treeUri, flags)
    }

    fun hasPersistedTreeGrant(contentResolver: ContentResolver, treeUri: Uri): Boolean =
        contentResolver.persistedUriPermissions.any { permission ->
            permission.uri == treeUri && permission.isReadPermission
        }

    fun resolveMediaStoreAvailability(hasPermission: Boolean): SourceAvailability =
        if (hasPermission) SourceAvailability.AVAILABLE else SourceAvailability.PERMISSION_REQUIRED

    fun resolveSafTreeAvailability(
        hasPersistedGrant: Boolean,
        isTreeReachable: Boolean
    ): SourceAvailability = when {
        !hasPersistedGrant -> SourceAvailability.REVOKED
        !isTreeReachable -> SourceAvailability.DETACHED
        else -> SourceAvailability.AVAILABLE
    }
}
