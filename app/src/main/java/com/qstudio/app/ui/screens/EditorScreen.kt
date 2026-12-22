package com.qstudio.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.qstudio.app.ai.VideoAutoCaptioner
import com.qstudio.app.domain.model.*
import com.qstudio.app.media.*
import com.qstudio.app.ui.theme.*
import com.qstudio.app.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun EditorScreen(viewModel: EditorViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recorder = remember(context) { VoiceoverRecorder(context) }
    val exporter = remember(context) { VideoExportEngine(context) }
    val prefs = remember(context) { context.getSharedPreferences("qstudio_ai", Context.MODE_PRIVATE) }

    var voStartMs by remember { mutableLongStateOf(0L) }
    var showExport by remember { mutableStateOf(false) }
    var exportName by remember { mutableStateOf("Q-studio_${System.currentTimeMillis() / 1000}") }
    var groqKey by remember { mutableStateOf(prefs.getString("groq_key", "").orEmpty()) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var isTranscribing by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearMessage()
        }
    }

    val pickVideos = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val items = uris.map { uri ->
                val retriever = MediaMetadataRetriever()
                val realDur = try {
                    retriever.setDataSource(context, uri)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 15000L
                } catch (_: Exception) {
                    15000L
                } finally {
                    try { retriever.release() } catch (_: Exception) {}
                }
                uri to realDur
            }
            viewModel.addClipsFromUris(items)
        }
    }

    val saveFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("video/mp4")
    ) { destUri ->
        if (destUri == null) return@rememberLauncherForActivityResult
        if (state.clips.none { it.uri != null }) {
            Toast.makeText(context, "Chọn ít nhất 1 video thật trước khi xuất", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        val tempFile = File(context.cacheDir, "qstudio_tmp_${System.currentTimeMillis()}.mp4")
        viewModel.setExporting(true, "Đang xuất ${state.exportRes}...")
        try {
            exporter.exportTimeline(
                clips = state.clips,
                outputFile = tempFile,
                onComplete = { file ->
                    try {
                        context.contentResolver.openOutputStream(destUri)?.use { out ->
                            file.inputStream().use { input -> input.copyTo(out) }
                        }
                        file.delete()
                        viewModel.setExporting(false, "Đã lưu file thành công!")
                    } catch (e: Exception) {
                        viewModel.setExporting(false, "Lỗi lưu file: ${e.message}")
                    }
                },
                onError = { err ->
                    viewModel.setExporting(false, "Lỗi xuất: ${err.message}")
                }
            )
        } catch (e: Exception) {
            viewModel.setExporting(false, "Không xuất được: ${e.message}")
        }
    }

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

    val activeClip = state.clips.firstOrNull { it.id == state.selectedClipId }
        ?: state.clips.firstOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .background(QStudioBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = {
                pickVideos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }) {
                Icon(Icons.Default.VideoLibrary, "Thư viện", tint = Color.White)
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
                if (activeClip?.uri != null && !showExport) {
                    VideoPreviewPlayer(
                        uri = activeClip.uri,
                        trimStartMs = activeClip.trimStartMs,
                        trimEndMs = activeClip.trimEndMs,
                        speed = activeClip.speed,
                        isPlaying = state.isPlaying,
                        muted = state.muted,
                        modifier = Modifier.fillMaxSize(),
                        onPositionChanged = { viewModel.seekTo(it) }
                    )
                } else if (activeClip?.uri == null) {
                    Button(
                        onClick = {
                            pickVideos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = QStudioCyan)
                    ) {
                        Text("Chọn video từ máy", color = Color(0xFF020617), fontWeight = FontWeight.Bold)
                    }
                }
                if (state.textOverlay.enabled && state.textOverlay.text.isNotBlank()) {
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
                    val widthDp = (clip.effectiveDurationMs / 35L).coerceAtLeast(80L).coerceAtMost(320L).toInt().dp
                    Box(
                        Modifier
                            .width(widthDp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E293B))
                            .border(
                                if (active) 2.dp else 1.dp,
                                if (active) QStudioCyan else Color(0xFF334155),
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { viewModel.selectClip(clip.id) }
                            .padding(6.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            "${clip.title} · ${formatClock(clip.effectiveDurationMs)}",
                            color = Color.White,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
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

        if (state.activeTool != EditorTool.NONE) {
            Row(
                Modifier.fillMaxWidth().background(QStudioSurface).horizontalScroll(rememberScrollState()).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (state.activeTool) {
                    EditorTool.EDIT -> {
                        AssistChip(onClick = { viewModel.splitSelectedClipAtPlayhead() }, label = { Text("Tách") })
                        AssistChip(onClick = { state.selectedClipId?.let { viewModel.updateClipSpeed(it, 1.5f) } }, label = { Text("1.5x") })
                        AssistChip(onClick = { viewModel.deleteSelectedClip() }, label = { Text("Xoá") })
                    }
                    EditorTool.TEXT -> {
                        OutlinedTextField(
                            value = state.textOverlay.text,
                            onValueChange = { viewModel.updateTextOverlay(it, true) },
                            placeholder = { Text("Nhập phụ đề...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.width(210.dp),
                            textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 12.sp)
                        )
                        AssistChip(
                            onClick = { viewModel.updateTextOverlay(state.textOverlay.text, !state.textOverlay.enabled) },
                            label = { Text(if (state.textOverlay.enabled) "Ẩn" else "Hiện") }
                        )
                    }
                    EditorTool.VOICEOVER -> {
                        Button(
                            onClick = {
                                if (state.isRecordingVoiceover) {
                                    val rec = recorder.stopRecording()
                                    if (rec != null) viewModel.addVoiceoverClip(rec.first.absolutePath, voStartMs, rec.second)
                                    else viewModel.setRecordingVoiceover(false)
                                } else {
                                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (ok) {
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
                        AssistChip(
                            onClick = {
                                if (isTranscribing) return@AssistChip
                                val uri = activeClip?.uri
                                if (uri == null) {
                                    Toast.makeText(context, "Chọn 1 video thật trước đã", Toast.LENGTH_SHORT).show()
                                    return@AssistChip
                                }
                                if (groqKey.isBlank()) {
                                    showKeyDialog = true
                                    return@AssistChip
                                }
                                isTranscribing = true
                                Toast.makeText(context, "AI đang tách âm & tạo phụ đề...", Toast.LENGTH_SHORT).show()
                                scope.launch {
                                    val res = VideoAutoCaptioner.transcribeVideo(context, uri, groqKey)
                                    isTranscribing = false
                                    res.onSuccess { text ->
                                        viewModel.applyAutoCaption(text)
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Lỗi tạo phụ đề", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            label = { Text(if (isTranscribing) "Đang nghe AI..." else "Phụ đề AI") }
                        )
                        AssistChip(onClick = { showKeyDialog = true }, label = { Text("Đổi Key") })
                        AssistChip(onClick = { viewModel.toggleAiBackgroundRemoval() }, label = { Text("Tách nền") })
                        AssistChip(onClick = { viewModel.applyAiAutoColor() }, label = { Text("Cân màu AI") })
                    }
                    EditorTool.FILTER -> FilterPreset.entries.forEach { f ->
                        AssistChip(onClick = { viewModel.setFilter(f) }, label = { Text(f.label) })
                    }
                    EditorTool.RATIO -> AspectRatioMode.entries.forEach { r ->
                        AssistChip(onClick = { viewModel.setAspectRatio(r) }, label = { Text(r.label) })
                    }
                    else -> Text("Sẵn sàng mở rộng ${state.activeTool.name}", color = Color(0xFF94A3B8), fontSize = 11.sp)
                }
            }
        }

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
            title = { Text("Xem trước & Xuất video", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (activeClip?.uri != null) {
                            VideoPreviewPlayer(
                                uri = activeClip.uri,
                                trimStartMs = activeClip.trimStartMs,
                                trimEndMs = activeClip.trimEndMs,
                                speed = activeClip.speed,
                                isPlaying = true,
                                muted = state.muted,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text("Chưa có video thật", color = Color.Gray, fontSize = 12.sp)
                        }
                        if (state.textOverlay.enabled && state.textOverlay.text.isNotBlank()) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp)
                            ) {
                                Text(
                                    state.textOverlay.text,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = exportName,
                        onValueChange = { exportName = it },
                        label = { Text("Tên file (.mp4)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 12.sp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("720P", "1080P", "4K").forEach { res ->
                            AssistChip(onClick = { viewModel.setExportConfig(res, state.exportFps) }, label = { Text(res, fontSize = 11.sp) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30, 60).forEach { fps ->
                            AssistChip(onClick = { viewModel.setExportConfig(state.exportRes, fps) }, label = { Text("$fps fps", fontSize = 11.sp) })
                        }
                    }
                    Text(
                        "Thời lượng: ${formatClock(state.totalDurationMs)} • ${state.exportRes} • ${state.exportFps}fps",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExport = false
                        val cleanName = exportName.trim().ifEmpty { "Q-studio_video" }
                            .removeSuffix(".mp4") + ".mp4"
                        saveFilePicker.launch(cleanName)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = QStudioCyan)
                ) {
                    Text("Chọn thư mục & Xuất", color = Color(0xFF020617), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExport = false }) { Text("Huỷ", color = Color(0xFF94A3B8)) }
            }
        )
    }

    if (showKeyDialog) {
        var tempKey by remember { mutableStateOf(groqKey) }
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            containerColor = QStudioSurface,
            title = { Text("Nhập Groq API Key (miễn phí)", color = Color.White, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Lấy key miễn phí tại console.groq.com/keys. Key chỉ lưu trên máy sếp.", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    OutlinedTextField(
                        value = tempKey,
                        onValueChange = { tempKey = it },
                        placeholder = { Text("gsk_...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 12.sp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        groqKey = tempKey.trim()
                        prefs.edit().putString("groq_key", groqKey).apply()
                        showKeyDialog = false
                        Toast.makeText(context, "Đã lưu key! Bấm lại Phụ đề AI", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = QStudioCyan)
                ) {
                    Text("Lưu key", color = Color(0xFF020617), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showKeyDialog = false }) { Text("Huỷ", color = Color(0xFF94A3B8)) }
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
