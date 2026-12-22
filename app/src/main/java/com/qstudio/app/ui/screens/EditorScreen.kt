package com.qstudio.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.autom

### Bước 11: Tạo file `app/src/main/java/com/qstudio/app/ui/screens/EditorScreen.kt`
1. Bấm **Add file → Create new file**, đặt tên: `app/src/main/java/com/qstudio/app/ui/screens/EditorScreen.kt`
2. Dán đoạn code sau vào rồi **Commit changes**:
```kotlin
package com.qstudio.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled

### Bước 11: Tạo file `app/src/main/java/com/qstudio/app/ui/screens/EditorScreen.kt`
1. Ở trang repo **Q-studio**, bấm **Add file → Create new file**.
2. Ô tên file nhập đúng: `app/src/main/java/com/qstudio/app/ui/screens/EditorScreen.kt`
3. Dán đoạn code này vào rồi bấm **Commit changes**:
```kotlin
package com.qstudio.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qstudio.app.domain.model.AspectRatioMode
import com.qstudio.app.domain.model.EditorTool
import com.qstudio.app.domain.model.FilterPreset
import com.qstudio.app.media.VideoExportEngine
import com.qstudio.app.media.VideoPreviewPlayer
import com.qstudio.app.media.VoiceoverRecorder
import com.qstudio.app.ui.theme.QStudioBg
import com.qstudio.app.ui.theme.QStudioCyan
import com.qstudio.app.ui.theme.QStudioRose
import com.qstudio.app.ui.theme.QStudioSurface
import com.qstudio.app.ui.theme.QStudioViolet
import com.qstudio.app.ui.viewmodel.EditorViewModel
import java.io.File

@Composable
fun EditorScreen(viewModel: EditorViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val recorder = remember(context) { VoiceoverRecorder(context) }
    val exporter = remember(context) { VideoExportEngine(context) }
    var voStartMs by remember { mutableLongStateOf(0L) }
    var showExport by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearMessage()
        }
    }

    val pickVideos = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris -> if (uris.isNotEmpty()) viewModel.addClipsFromUris(uris) }

    val requestMic = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { ok ->
        if (ok) {
            voStartMs = state.currentTimeMs
            recorder.startRecording()
            viewModel.setRecordingVoiceover(true)
        } else {
            Toast.makeText(context, "Cần cấp quyền Micro để ghi âm", Toast.LENGTH_SHORT).show()
        }
    }

    val currentClip = state.clips.firstOrNull { it.id == state.selectedClipId }
        ?: state.clips.firstOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .background(QStudioBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Thanh trên cùng
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = {
                pickVideos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }) {
                Icon(Icons.Default.VideoLibrary, "Mở thư viện", tint = Color.White)
            }
            Surface(
                color = Color(0xFF1E2430),
                shape = RoundedCornerShape(50),
                modifier = Modifier.clickable { showExport = true }
            ) {
                Text(
                    "${state.exportRes} • ${state.exportFps}fps",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Button(
                onClick = { showExport = true },
                enabled = !state.isExporting,
                colors = ButtonDefaults.buttonColors(containerColor = QStudioCyan),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    if (state.isExporting) "Đang xuất" else "Xuất",
                    color = Color(0xFF020617),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        // Khung xem trước video
        Box(
            Modifier.weight(1f).fillMaxWidth().background(Color(0xFF090B0F)).padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(state.ratioMode.ratio)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF161B26))
                    .border(
                        if (state.aiBackgroundRemoved) 2.dp else 1.dp,
                        if (state.aiBackgroundRemoved) QStudioViolet else Color(0xFF283040),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (currentClip?.uri != null) {
                    VideoPreviewPlayer(
                        uri = currentClip.uri,
                        trimStartMs = currentClip.trimStartMs,
                        trimEndMs = currentClip.trimEndMs,
                        speed = currentClip.speed,
                        isPlaying = state.isPlaying,
                        muted = state.muted,
                        modifier = Modifier.fillMaxSize(),
                        onPositionChanged = { viewModel.seekTo(it) }
                    )
                } else {
                    Button(
                        onClick = {
                            pickVideos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = QStudioCyan)
                    ) {
                        Text("Chọn video từ máy", color = Color(0xFF020617), fontWeight = FontWeight.Bold)
                    }
                }
                if (state.textOverlay.enabled) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp, start = 12.dp, end = 12.dp)
                    ) {
                        Text(
                            state.textOverlay.text,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Điều khiển phát video
        Row(
            Modifier.fillMaxWidth().height(48.dp).background(QStudioBg).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${formatClock(state.currentTimeMs)} / ${formatClock(state.totalDurationMs)}",
                color = Color(0xFFE2E8F0),
                fontSize = 11.sp
            )
            IconButton(
                onClick = { viewModel.togglePlay() },
                modifier = Modifier.size(36.dp).background(Color.White, CircleShape)
            ) {
                Icon(
                    if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    "Phát",
                    tint = Color(0xFF020617)
                )
            }
            Row {
                IconButton(onClick = { viewModel.toggleMute() }) {
                    Icon(
                        if (state.muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        "Âm thanh",
                        tint = Color.White
                    )
                }
                TextButton(onClick = { viewModel.undo() }, enabled = state.canUndo) {
                    Text("Hoàn tác", color = if (state.canUndo) Color.White else Color.Gray, fontSize = 10.sp)
                }
            }
        }

        // Dòng thời gian (Timeline)
        Column(
            Modifier.fillMaxWidth().height(136.dp).background(Color(0xFF12151D)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.clips.forEach { clip ->
                    val active = clip.id == state.selectedClipId
                    Box(
                        Modifier
                            .width((clip.effectiveDurationMs / 35L).coerceAtLeast(80L).dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E293B))
                            .border(if (active) 2.dp else 1.dp, if (active) QStudioCyan else Color(0xFF334155), RoundedCornerShape(8.dp))
                            .clickable { viewModel.selectClip(clip.id) }
                            .padding(6.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text("${clip.title} (${clip.speed}x)", color = Color.White, fontSize = 10.sp, maxLines = 1)
                    }
                }
                IconButton(
                    onClick = {
                        pickVideos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    modifier = Modifier.size(34.dp).background(Color(0xFF1E293B), RoundedCornerShape(8.dp))
                ) {
                    Icon(Icons.Default.Add, "Thêm clip", tint = Color.White)
                }
            }
            Surface(
                color = QStudioRose.copy(alpha = 0.16f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth().height(26.dp).clickable { viewModel.selectTool(EditorTool.VOICEOVER) }
            ) {
                Box(Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                    Text(
                        if (state.isRecordingVoiceover) "● Đang ghi âm..."
                        else if (state.voiceovers.isEmpty()) "+ Lồng tiếng trực tiếp"
                        else "Đã lưu ${state.voiceovers.size} đoạn lồng tiếng",
                        color = if (state.isRecordingVoiceover) QStudioRose else Color(0xFFFDA4AF),
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Bảng công cụ phụ
        if (state.activeTool != EditorTool.NONE) {
            Row(
                Modifier.fillMaxWidth().background(QStudioSurface).horizontalScroll(rememberScrollState()).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (state.activeTool) {
                    EditorTool.EDIT -> {
                        AssistChip(onClick = { viewModel.splitSelectedClipAtPlayhead() }, label = { Text("Tách") })
                        AssistChip(onClick = { state.selectedClipId?.let { viewModel.updateClipSpeed(it, 1.5f) } }, label = { Text("1.5x") })
                        AssistChip(onClick = { viewModel.deleteSelectedClip() }, label = { Text("Xoá") })
                    }
                    EditorTool.VOICEOVER -> {
                        Button(
                            onClick = {
                                if (state.isRecordingVoiceover) {
                                    val rec = recorder.stopRecording()
                                    if (rec != null) viewModel.addVoiceoverClip(rec.first.absolutePath, voStartMs, rec.second)
                                    else viewModel.setRecordingVoiceover(false)
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        voStartMs = state.currentTimeMs
                                        recorder.startRecording()
                                        viewModel.setRecordingVoiceover(true)
                                    } else {
                                        requestMic.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = QStudioRose)
                        ) {
                            Icon(if (state.isRecordingVoiceover) Icons.Default.Stop else Icons.Default.Mic, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isRecordingVoiceover) "Dừng ghi" else "Ghi âm", color = Color.White, fontSize = 12.sp)
                        }
                    }
                    EditorTool.AI_FREE -> {
                        AssistChip(onClick = { viewModel.applyAutoCaption("Phụ đề AI offline (Whisper Tiny)") }, label = { Text("Phụ đề AI") })
                        AssistChip(onClick = { viewModel.toggleAiBackgroundRemoval() }, label = { Text("Tách nền") })
                        AssistChip(onClick = { viewModel.applyAiAutoColor() }, label = { Text("Cân màu AI") })
                    }
                    EditorTool.FILTER -> FilterPreset.entries.forEach { f ->
                        AssistChip(onClick = { viewModel.setFilter(f) }, label = { Text(f.label) })
                    }
                    EditorTool.RATIO -> AspectRatioMode.entries.forEach { r ->
                        AssistChip(onClick = { viewModel.setAspectRatio(r) }, label = { Text(r.label) })
                    }
                    else -> Text("Sẵn sàng mở rộng tính năng ${state.activeTool.name}", color = Color(0xFF94A3B8), fontSize = 11.sp)
                }
            }
        }

        // Thanh công cụ dưới cùng
        Row(
            Modifier.fillMaxWidth().height(64.dp).background(QStudioBg).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BottomTab("Chỉnh sửa", Icons.Default.ContentCut, state.activeTool == EditorTool.EDIT) { viewModel.selectTool(EditorTool.EDIT) }
            BottomTab("Âm thanh", Icons.Default.MusicNote, state.activeTool == EditorTool.AUDIO) { viewModel.selectTool(EditorTool.AUDIO) }
            BottomTab("Lồng tiếng", Icons.Default.Mic, state.activeTool == EditorTool.VOICEOVER, QStudioRose) { viewModel.selectTool(EditorTool.VOICEOVER) }
            BottomTab("Văn bản", Icons.Default.Title, state.activeTool == EditorTool.TEXT) { viewModel.selectTool(EditorTool.TEXT) }
            BottomTab("AI Free", Icons.Default.AutoAwesome, state.activeTool == EditorTool.AI_FREE, QStudioViolet) { viewModel.selectTool(EditorTool.AI_FREE) }
            BottomTab("Bộ lọc", Icons.Default.Tune, state.activeTool == EditorTool.FILTER) { viewModel.selectTool(EditorTool.FILTER) }
            BottomTab("Tỉ lệ", Icons.Default.Crop, state.activeTool == EditorTool.RATIO) { viewModel.selectTool(EditorTool.RATIO) }
        }
    }

    if (showExport) {
        AlertDialog(
            onDismissRequest = { showExport = false },
            containerColor = QStudioSurface,
            title = { Text("Xuất video Q-studio", color = Color.White, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("720P", "1080P", "4K").forEach { res ->
                            AssistChip(onClick = { viewModel.setExportConfig(res, state.exportFps) }, label = { Text(res) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60).forEach { fps ->
                            AssistChip(onClick = { viewModel.setExportConfig(state.exportRes, fps) }, label = { Text("$fps fps") })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExport = false
                        if (state.clips.none { it.uri != null }) {
                            Toast.makeText(context, "Chọn ít nhất 1 video thật trước khi xuất", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val out = File(context.getExternalFilesDir(null), "qstudio_${System.currentTimeMillis()}.mp4")
                        viewModel.setExporting(true, "Đang xuất ${state.exportRes}...")
                        exporter.exportTimeline(
                            clips = state.clips,
                            outputFile = out,
                            onComplete = { viewModel.setExporting(false, "Xuất thành công: ${it.name}") },
                            onError = { viewModel.setExporting(false, "Lỗi xuất: ${it.message}") }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = QStudioCyan)
                ) {
                    Text("Xuất MP4", color = Color(0xFF020617), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExport = false }) { Text("Huỷ", color = Color(0xFF94A3B8)) }
            }
        )
    }
}

@Composable
private fun BottomTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color = QStudioCyan,
    onClick: () -> Unit
) {
    Column(
        Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, label, tint = if (selected) accent else Color(0xFFCBD5E1), modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (selected) accent else Color(0xFFCBD5E1), fontSize = 10.sp, maxLines = 1)
    }
}

private fun formatClock(ms: Long): String {
    val sec = (ms / 1000.0).coerceAtLeast(0.0)
    return String.format("%02d:%04.1f", (sec / 60).toInt(), sec % 60)
}
