package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomConfirmDialog
import com.choom.app.core.design.components.ChoomErrorBanner
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.components.ChoomTextField
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.ui.model.MetadataDraft
import com.choom.app.ui.model.MetadataWriteStatus
import com.choom.app.ui.state.ChoomAppUiState

@Composable
fun MetadataEditorScreen(
    state: ChoomAppUiState,
    onBack: () -> Unit,
    onDraftChange: ((MetadataDraft) -> MetadataDraft) -> Unit,
    onConfirmSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val draft = state.metadataDraft ?: return
    val track = state.tracks.firstOrNull { it.id == draft.trackId } ?: state.currentTrack ?: return
    var showWriteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(ChoomSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space4)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
        ) {
            ChoomIconButton(onClick = onBack, outlined = tokens.elevation.usesHardShadow) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Track details & tags",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = track.technicalDetail,
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSecondary
                )
            }
        }

        ChoomCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Target audio file",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.colors.textPrimary
                )
                ChoomTagBadge(text = track.sourceLabel)
            }
            Spacer(modifier = Modifier.height(ChoomSpacing.space1))
            Text(
                text = draft.filePath,
                style = ChoomMonoStyle,
                color = tokens.colors.textSubtle
            )
            Spacer(modifier = Modifier.height(ChoomSpacing.space3))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Write embedded tags to file",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.colors.textPrimary
                    )
                    Text(
                        text = when {
                            !draft.embeddedWriteSupported -> draft.formatCapabilityNote
                            draft.writeToEmbeddedFile -> "Writes ID3/Vorbis tags with backup and read-back verification."
                            else -> "Library-only override; original audio file remains untouched."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.colors.textSecondary
                    )
                }
                Switch(
                    checked = draft.writeToEmbeddedFile,
                    enabled = draft.embeddedWriteSupported,
                    onCheckedChange = { checked ->
                        onDraftChange { it.copy(writeToEmbeddedFile = checked) }
                    }
                )
            }
        }

        when (val status = state.metadataWriteStatus) {
            is MetadataWriteStatus.Saving -> {
                ChoomCard {
                    Text(
                        text = if (draft.writeToEmbeddedFile) {
                            "Backing up audio file, writing tags, and running read-back verification..."
                        } else {
                            "Saving library metadata..."
                        },
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                }
            }
            is MetadataWriteStatus.Verified -> {
                ChoomCard(borderColor = tokens.colors.success) {
                    Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = tokens.colors.success
                            )
                            Text(
                                text = if (status.embeddedFileWritten) {
                                    "Embedded tags written and read-back verified."
                                } else {
                                    "Library metadata saved."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.success
                            )
                        }
                        if (status.details.isNotEmpty()) {
                            Text(
                                text = status.details.joinToString(" · "),
                                style = ChoomMonoStyle,
                                color = tokens.colors.textSecondary
                            )
                        }
                    }
                }
            }
            is MetadataWriteStatus.Failed -> {
                val extra = buildString {
                    append(status.message)
                    if (status.originalFileIntact) append(" Original file remains intact.")
                    if (!status.recoveryInstruction.isNullOrBlank()) {
                        append(" ")
                        append(status.recoveryInstruction)
                    }
                }
                ChoomErrorBanner(
                    title = "Metadata write did not complete",
                    message = extra
                )
            }
            else -> Unit
        }

        ChoomCard(emphasized = true) {
            Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)) {
                ChoomTextField(
                    value = draft.title,
                    onValueChange = { value -> onDraftChange { it.copy(title = value) } },
                    label = "Title",
                    errorText = if (draft.title.isBlank()) "Title is required" else null
                )
                ChoomTextField(
                    value = draft.artist,
                    onValueChange = { value -> onDraftChange { it.copy(artist = value) } },
                    label = "Artist"
                )
                ChoomTextField(
                    value = draft.album,
                    onValueChange = { value -> onDraftChange { it.copy(album = value) } },
                    label = "Album"
                )
                ChoomTextField(
                    value = draft.albumArtist,
                    onValueChange = { value -> onDraftChange { it.copy(albumArtist = value) } },
                    label = "Album artist"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomTextField(
                        value = draft.trackNumber,
                        onValueChange = { value -> onDraftChange { it.copy(trackNumber = value) } },
                        label = "Track #",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    ChoomTextField(
                        value = draft.discNumber,
                        onValueChange = { value -> onDraftChange { it.copy(discNumber = value) } },
                        label = "Disc #",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    ChoomTextField(
                        value = draft.year,
                        onValueChange = { value -> onDraftChange { it.copy(year = value) } },
                        label = "Year",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
        ) {
            ChoomButton(
                onClick = onBack,
                variant = ChoomButtonVariant.OUTLINED,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            ChoomButton(
                onClick = { showWriteConfirm = true },
                modifier = Modifier.weight(1f)
            ) {
                Text("Review & save")
            }
        }
    }

    if (showWriteConfirm) {
        ChoomConfirmDialog(
            title = if (draft.writeToEmbeddedFile) {
                "Write tags to audio file?"
            } else {
                "Save library metadata?"
            },
            body = if (draft.writeToEmbeddedFile) {
                "CHOOM will update embedded tags in ${draft.filePath} and verify the written file before updating the library."
            } else {
                "CHOOM will update the library index only. The underlying audio file will not be modified."
            },
            confirmLabel = "Save",
            onConfirm = {
                onConfirmSave()
                showWriteConfirm = false
            },
            onDismiss = { showWriteConfirm = false }
        )
    }
}
