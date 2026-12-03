package com.choom.app.core.permissions

import android.Manifest
import android.os.Build
import com.choom.app.core.model.SourceAvailability
import org.junit.Assert.assertEquals
import org.junit.Test

class StoragePermissionHelperTest {

    private val helper = StoragePermissionHelper()

    @Test
    fun `requiredAudioPermissions returns READ_EXTERNAL_STORAGE on API 26 to 32`() {
        assertEquals(
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            helper.requiredAudioPermissions(Build.VERSION_CODES.O)
        )
        assertEquals(
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            helper.requiredAudioPermissions(Build.VERSION_CODES.S_V2)
        )
    }

    @Test
    fun `requiredAudioPermissions returns READ_MEDIA_AUDIO on API 33 plus`() {
        assertEquals(
            listOf(Manifest.permission.READ_MEDIA_AUDIO),
            helper.requiredAudioPermissions(Build.VERSION_CODES.TIRAMISU)
        )
        assertEquals(
            listOf(Manifest.permission.READ_MEDIA_AUDIO),
            helper.requiredAudioPermissions(36)
        )
    }

    @Test
    fun `resolveMediaStoreAvailability maps permission state accurately`() {
        assertEquals(SourceAvailability.AVAILABLE, helper.resolveMediaStoreAvailability(true))
        assertEquals(SourceAvailability.PERMISSION_REQUIRED, helper.resolveMediaStoreAvailability(false))
    }

    @Test
    fun `resolveSafTreeAvailability distinguishes revoked and detached states`() {
        assertEquals(
            SourceAvailability.REVOKED,
            helper.resolveSafTreeAvailability(hasPersistedGrant = false, isTreeReachable = false)
        )
        assertEquals(
            SourceAvailability.DETACHED,
            helper.resolveSafTreeAvailability(hasPersistedGrant = true, isTreeReachable = false)
        )
        assertEquals(
            SourceAvailability.AVAILABLE,
            helper.resolveSafTreeAvailability(hasPersistedGrant = true, isTreeReachable = true)
        )
    }
}
