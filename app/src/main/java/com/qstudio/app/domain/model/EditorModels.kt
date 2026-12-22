package com.qstudio.app.domain.model

import android.net.Uri
import java.util.UUID

data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val uri: Uri? = null,
    val durationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = durationMs,
    val speed: Float = 1.0f,
    val volume: Float = 1.0f
) {
    val effectiveDurationMs: Long
        get() = ((trimEndMs - trimStartMs).coerceAtLeast(300L) / speed).toLong()
}

data class VoiceoverClip(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val filePath: String,
    val startMs: Long,
    val durationMs: Long,
    val volume: Float = 1.0f
)

data class TextOverlay(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long = 0L,
    val durationMs: Long = 5000L,
    val fontSizeSp: Float = 18f,
    val enabled: Boolean = true
)

data class CaptionSegment(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val endMs: Long
)

enum class FilterPreset(val label: String) {
    NONE("Gốc"),
    WARM("Ấm áp"),
    CINEMA("Điện ảnh"),
    BW("Đen trắng"),
    VIVID("Tươi sáng"),
    VINTAGE("Cổ điển")
}

enum class TransitionType(val label: String) {
    NONE("Không"),
    FADE("Mờ dần"),
    SLIDE("Trượt"),
    ZOOM("Phóng to")
}

enum class AspectRatioMode(val label: String, val ratio: Float) {
    PORTRAIT_9_16("9:16", 9f / 16f),
    SQUARE_1_1("1:1", 1f),
    LANDSCAPE_16_9("16:9", 16f / 9f)
}

enum class EditorTool {
    NONE, EDIT, AUDIO, VOICEOVER, TEXT, AI_FREE, FILTER, TRANSITION, RATIO
}

data class EditorUiState(
    val clips: List<VideoClip> = emptyList(),
    val voiceovers: List<VoiceoverClip> = emptyList(),
    val textOverlay: TextOverlay = TextOverlay(text = "Chào buổi sáng Đà Nẵng"),
    val captions: List<CaptionSegment> = emptyList(),
    val selectedClipId: String? = null,
    val currentTimeMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isRecordingVoiceover: Boolean = false,
    val activeTool: EditorTool = EditorTool.NONE,
    val filterPreset: FilterPreset = FilterPreset.NONE,
    val transitionType: TransitionType = TransitionType.FADE,
    val ratioMode: AspectRatioMode = AspectRatioMode.PORTRAIT_9_16,
    val aiBackgroundRemoved: Boolean = false,
    val aiColorEnhanced: Boolean = false,
    val muted: Boolean = false,
    val exportRes: String = "1080P",
    val exportFps: Int = 30,
    val isExporting: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val statusMessage: String? = null
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.effectiveDurationMs }
}
