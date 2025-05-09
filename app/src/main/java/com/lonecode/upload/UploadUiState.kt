package com.lonecode.upload


import android.net.Uri
import com.lonecode.data.models.upload.SemesterLtpData
import kotlinx.serialization.json.JsonElement

enum class UploadStatus { IDLE, UPLOADING, SUCCESS, ERROR }

data class UploadItemState(
    val semester: Int,
    val status: UploadStatus = UploadStatus.IDLE,
    val progress: Float = 0f,
    val fileName: String? = null,
    val fileUri: Uri? = null,
    val errorMessage: String? = null // Added field for specific item errors
)

data class UploadScreenState(
    val selectedSemesterType: String? = null,
    val uploadItems: List<UploadItemState> = emptyList(),
    val isUploadAllEnabled: Boolean = false,
    val isUploadingAll: Boolean = false,
    val overallUploadMessage: String? = null,
    val showLtpDialog: Boolean = false,
    val ltpDataForNav: List<SemesterLtpData>? = null
)