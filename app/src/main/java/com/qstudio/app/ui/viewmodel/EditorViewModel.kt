package com.qstudio.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.qstudio.app.domain.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.ArrayDeque
import java.util.UUID

class EditorViewModel : ViewModel() {

    private val undoStack = ArrayDeque<EditorUiState>()
    private val redoStack = ArrayDeque<EditorUiState>()

    private val _uiState = MutableStateFlow(
        EditorUiState(
            clips = listOf(
                VideoClip(title = "Cầu biển hoàng hôn", durationMs = 5000L),
                VideoClip(title = "Cà phê sáng", durationMs = 5000L),
                VideoClip(title = "Phố đèn lồng", durationMs = 5000L)
            )
        ).let { it.copy(selectedClipId = it.clips.firstOrNull()?.id) }
    )
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private fun saveSnapshot() {
        undoStack.addLast(_uiState.value.copy(statusMessage = null))
        if (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
    }

    fun selectTool(tool: EditorTool) {
        _uiState.update { it.copy(activeTool = if (it.activeTool == tool) EditorTool.NONE else tool) }
    }

    fun selectClip(clipId: String) {
        _uiState.update { it.copy(selectedClipId = clipId) }
    }

    fun seekTo(timeMs: Long) {
        _uiState.update { it.copy(currentTimeMs = timeMs.coerceIn(0L, it.totalDurationMs)) }
    }

    fun togglePlay() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun toggleMute() {
        _uiState.update { it.copy(muted = !it.muted) }
    }

    fun updateTextOverlay(text: String, enabled: Boolean = true) {
        _uiState.update {
            it.copy(textOverlay = it.textOverlay.copy(text = text, enabled = enabled))
        }
    }

    fun addCaptionAtCurrentTime(text: String, durationMs: Long = 3000L) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        saveSnapshot()
        val start = _uiState.value.currentTimeMs
        val seg = CaptionSegment(text = clean, startMs = start, endMs = start + durationMs)
        _uiState.update {
            it.copy(
                captions = (it.captions + seg).sortedBy { c -> c.startMs },
                textOverlay = it.textOverlay.copy(text = clean, enabled = true),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = "Đã thêm phụ đề tại ${start / 1000}s"
            )
        }
    }

    fun shiftCaptionTiming(id: String, deltaStartMs: Long, deltaEndMs: Long) {
        _uiState.update { state ->
            state.copy(
                captions = state.captions.map { c ->
                    if (c.id == id) {
                        val newStart = (c.startMs + deltaStartMs).coerceAtLeast(0L)
                        val newEnd = (c.endMs + deltaEndMs).coerceAtLeast(newStart + 500L)
                        c.copy(startMs = newStart, endMs = newEnd)
                    } else c
                }
            )
        }
    }

    fun deleteCaption(id: String) {
        saveSnapshot()
        _uiState.update {
            it.copy(
                captions = it.captions.filterNot { c -> c.id == id },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun splitSelectedClipAtPlayhead() {
        val current = _uiState.value
        var elapsed = 0L
        val targetIndex = current.clips.indexOfFirst { clip ->
            val end = elapsed + clip.effectiveDurationMs
            val inside = current.currentTimeMs > elapsed + 400L && current.currentTimeMs < end - 400L
            if (!inside) elapsed = end
            inside
        }
        if (targetIndex == -1) {
            _uiState.update { it.copy(statusMessage = "Đưa thanh thời gian vào giữa clip để tách") }
            return
        }

        saveSnapshot()
        val clip = current.clips[targetIndex]
        val splitPoint = clip.trimStartMs + ((current.currentTimeMs - elapsed) * clip.speed).toLong()
        val left = clip.copy(trimEndMs = splitPoint)
        val right = clip.copy(
            id = UUID.randomUUID().toString(),
            title = "${clip.title} (2)",
            trimStartMs = splitPoint
        )
        val updated = current.clips.toMutableList().apply {
            set(targetIndex, left)
            add(targetIndex + 1, right)
        }
        _uiState.update {
            it.copy(
                clips = updated,
                selectedClipId = right.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = "Đã tách clip thành 2 phần"
            )
        }
    }

    fun updateClipSpeed(clipId: String, speed: Float) {
        saveSnapshot()
        _uiState.update { state ->
            state.copy(
                clips = state.clips.map { if (it.id == clipId) it.copy(speed = speed.coerceIn(0.25f, 4f)) else it },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun deleteSelectedClip() {
        val selectedId = _uiState.value.selectedClipId ?: return
        deleteClipById(selectedId)
    }

    fun deleteClipById(clipId: String) {
        val current = _uiState.value
        if (current.clips.size <= 1) {
            _uiState.update { it.copy(statusMessage = "Cần giữ lại ít nhất 1 clip") }
            return
        }
        saveSnapshot()
        val updated = current.clips.filterNot { it.id == clipId }
        _uiState.update {
            it.copy(
                clips = updated,
                selectedClipId = updated.firstOrNull()?.id,
                currentTimeMs = it.currentTimeMs.coerceAtMost(updated.sumOf { c -> c.effectiveDurationMs }),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = "Đã xoá clip"
            )
        }
    }

    fun addClipsFromUris(items: List<Pair<Uri, Long>>) {
        if (items.isEmpty()) return
        saveSnapshot()
        val existingCount = _uiState.value.clips.size
        val newClips = items.mapIndexed { idx, (uri, durMs) ->
            VideoClip(
                title = "Clip ${existingCount + idx + 1}",
                uri = uri,
                durationMs = durMs.coerceAtLeast(1000L)
            )
        }
        val replaceSampleOnly = _uiState.value.clips.all { it.uri == null }
        val finalClips = if (replaceSampleOnly) newClips else _uiState.value.clips + newClips
        _uiState.update {
            it.copy(
                clips = finalClips,
                selectedClipId = finalClips.firstOrNull()?.id,
                currentTimeMs = 0L,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = "Đã nhập ${newClips.size} video từ thư viện"
            )
        }
    }

    fun setRecordingVoiceover(recording: Boolean) {
        _uiState.update {
            it.copy(
                isRecordingVoiceover = recording,
                isPlaying = recording,
                statusMessage = if (recording) "Đang ghi âm lồng tiếng..." else it.statusMessage
            )
        }
    }

    fun addVoiceoverClip(filePath: String, startMs: Long, durationMs: Long) {
        saveSnapshot()
        val idx = _uiState.value.voiceovers.size + 1
        val vo = VoiceoverClip(
            label = "Giọng $idx",
            filePath = filePath,
            startMs = startMs,
            durationMs = durationMs.coerceAtLeast(500L)
        )
        _uiState.update {
            it.copy(
                voiceovers = it.voiceovers + vo,
                isRecordingVoiceover = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = "Đã thêm đoạn lồng tiếng ${vo.label}"
            )
        }
    }

    fun setFilter(preset: FilterPreset) {
        saveSnapshot()
        _uiState.update {
            it.copy(filterPreset = preset, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
    }

    fun setTransition(type: TransitionType) {
        saveSnapshot()
        _uiState.update {
            it.copy(transitionType = type, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        saveSnapshot()
        _uiState.update {
            it.copy(ratioMode = mode, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
    }

    fun toggleAiBackgroundRemoval() {
        saveSnapshot()
        _uiState.update {
            it.copy(
                aiBackgroundRemoved = !it.aiBackgroundRemoved,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = if (!it.aiBackgroundRemoved) "Đã bật tách nền MediaPipe" else "Đã tắt tách nền AI"
            )
        }
    }

    fun applyAiAutoColor() {
        saveSnapshot()
        _uiState.update {
            it.copy(
                aiColorEnhanced = !it.aiColorEnhanced,
                filterPreset = if (!it.aiColorEnhanced) FilterPreset.VIVID else FilterPreset.NONE,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = if (!it.aiColorEnhanced) "AI đã cân màu tự động" else "Đã khôi phục màu gốc"
            )
        }
    }

    fun applyAutoCaption(generatedText: String) {
        saveSnapshot()
        _uiState.update {
            it.copy(
                textOverlay = it.textOverlay.copy(text = generatedText, enabled = true),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = "Whisper AI đã tạo phụ đề tự động"
            )
        }
    }

    fun setExportConfig(res: String, fps: Int) {
        _uiState.update { it.copy(exportRes = res, exportFps = fps) }
    }

    fun setExporting(exporting: Boolean, message: String? = null) {
        _uiState.update { it.copy(isExporting = exporting, statusMessage = message ?: it.statusMessage) }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(_uiState.value)
        val prev = undoStack.removeLast()
        _uiState.value = prev.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty(), statusMessage = "Đã hoàn tác")
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(_uiState.value)
        val next = redoStack.removeLast()
        _uiState.value = next.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty(), statusMessage = "Đã làm lại")
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}

