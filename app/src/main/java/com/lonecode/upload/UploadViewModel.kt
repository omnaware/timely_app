package com.lonecode.upload

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.lonecode.data.RetrofitInstance
import com.lonecode.data.models.upload.ApiErrorResponse
import com.lonecode.data.models.upload.ProgressRequestBody
import com.lonecode.data.models.upload.UploadResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException

class UploadViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(UploadScreenState())
    val uiState: StateFlow<UploadScreenState> = _uiState.asStateFlow()

    private val apiService = RetrofitInstance.api

    private val gson: Gson by lazy {
        try {
            Gson()
        } catch (e: Throwable) {
            Log.e("UploadViewModel", "Error initializing Gson", e)
            Gson() // Fallback
        }
    }

    private val evenSemesters = listOf(4, 6, 8)
    private val oddSemesters = listOf(3, 5, 7)

    // --- Core Logic Functions ---

    fun updateSemesterType(type: String?) {
        _uiState.update { currentState ->
            if (currentState.isUploadingAll) {
                Log.w("UploadViewModel", "Attempted to change semester type during active upload. Ignoring.")
                return@update currentState
            }
            val semesters = when (type?.lowercase()) {
                "even" -> evenSemesters
                "odd" -> oddSemesters
                else -> emptyList()
            }
            currentState.copy(
                selectedSemesterType = type,
                uploadItems = semesters.map { UploadItemState(semester = it) },
                isUploadAllEnabled = false,
                isUploadingAll = false,
                overallUploadMessage = null,
                showLtpDialog = false,
                ltpDataForNav = null
            )
        }
    }

    fun onFileSelected(semester: Int, uri: Uri?, context: Context) {
        if (uri == null) return
        val safeContext = context.applicationContext ?: context
        val fileName = getFileName(safeContext.contentResolver, uri)

        _uiState.update { currentState ->
            val updatedItems = currentState.uploadItems.map { item ->
                if (item.semester == semester) {
                    item.copy(
                        fileUri = uri,
                        fileName = fileName,
                        status = UploadStatus.IDLE,
                        progress = 0f,
                        errorMessage = null
                    )
                } else { item }
            }
            val allFilesSelected = updatedItems.isNotEmpty() && updatedItems.all { it.fileUri != null }
            currentState.copy(
                uploadItems = updatedItems,
                isUploadAllEnabled = allFilesSelected,
                overallUploadMessage = null
            )
        }
    }

    fun dismissLtpDialog() {
        _uiState.update { it.copy(showLtpDialog = false, ltpDataForNav = null) }
    }

    fun clearLtpDataForNavigation() {
        _uiState.update { it.copy(ltpDataForNav = null) }
    }

    fun uploadAllSelectedFiles(context: Context) {
        val currentState = _uiState.value
        if (!currentState.isUploadAllEnabled || currentState.isUploadingAll) {
            Log.w("UploadViewModel", "UploadAll trigger ignored: Not enabled or already uploading.")
            return
        }

        val itemsToUpload = currentState.uploadItems.filter { it.fileUri != null }
        val semesterType = currentState.selectedSemesterType?.lowercase()
        if (semesterType == null || itemsToUpload.isEmpty()) {
            _uiState.update { it.copy(overallUploadMessage = "Cannot start upload: Semester type or files missing.") }
            return
        }

        val safeContext = context.applicationContext ?: context

        _uiState.update { it.copy(isUploadingAll = true, overallUploadMessage = "Preparing upload...", showLtpDialog = false, ltpDataForNav = null) }

        viewModelScope.launch {
            var overallSuccess = false
            try {
                // 1. Prepare Multipart Parts
                val semPart: RequestBody = semesterType.toRequestBody("text/plain".toMediaTypeOrNull())
                // *** MODIFIED: Prepare all file parts under the single key "files" ***
                val fileParts = prepareFileParts(safeContext, itemsToUpload) // Pass safe context

                if (fileParts == null) {
                    _uiState.update { it.copy(isUploadingAll = false, overallUploadMessage = "Upload cancelled: File preparation error.") }
                    return@launch
                }

                // 2. Execute API Call
                _uiState.update { it.copy(overallUploadMessage = "Uploading...") }
                Log.i("UploadViewModel", "Executing API call with ${fileParts.size} files under 'files' key for sem '$semesterType'")
                // Assuming your apiService.uploadFiles signature now accepts List<MultipartBody.Part>
                // for the 'files' parameter, or is adapted accordingly.
                val response = apiService.uploadFiles(semPart, fileParts)

                // 3. Handle Response
                if (response.isSuccessful && response.body() != null) {
                    overallSuccess = handleSuccessfulResponse(response.body()!!)
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("UploadViewModel", "API Error: ${response.code()}, Body: $errorBody")
                    handleApiErrorResponse(errorBody, itemsToUpload)
                }

            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.string()
                Log.e("UploadViewModel", "HTTP Exception: ${e.code()}, Body: $errorBody", e)
                handleApiErrorResponse(errorBody, itemsToUpload)
            } catch (e: IOException) {
                Log.e("UploadViewModel", "Network/IO Exception during upload", e)
                itemsToUpload.forEach { updateItemStatus(it.semester, UploadStatus.ERROR, 0f, "Network/File error") }
                _uiState.update { it.copy(overallUploadMessage = "Upload failed: Network or File error.") }
            } catch (e: Exception) {
                Log.e("UploadViewModel", "Unexpected Exception during upload", e)
                itemsToUpload.forEach { if (it.status == UploadStatus.UPLOADING) updateItemStatus(it.semester, UploadStatus.ERROR, 0f, "Unexpected upload error") }
                _uiState.update { it.copy(overallUploadMessage = "Upload failed: Unexpected error.") }
            } finally {
                _uiState.update { currentFinalState ->
                    val finalMessage = if (overallSuccess && currentFinalState.showLtpDialog) {
                        currentFinalState.overallUploadMessage
                    } else if (!overallSuccess && currentFinalState.overallUploadMessage?.contains("failed", ignoreCase=true) == true) {
                        currentFinalState.overallUploadMessage
                    } else if (!overallSuccess) {
                        "Upload process finished with errors."
                    } else {
                        currentFinalState.overallUploadMessage ?: "Upload finished."
                    }
                    currentFinalState.copy(
                        isUploadingAll = false,
                        overallUploadMessage = if(currentFinalState.showLtpDialog) null else finalMessage
                    )
                }
            }
        }
    }

    // --- Helper Functions ---

    // Still potentially needed for parsing specific *error* responses if they use old keys
    private fun getPartNameForSemester(semester: Int): String? {
        return when (semester) {
            3 -> "sem3_file"; 4 -> "sem4_file"; 5 -> "sem5_file";
            6 -> "sem6_file"; 7 -> "sem7_file"; 8 -> "sem8_file";
            else -> null.also { Log.e("UploadViewModel", "Invalid semester number for part name mapping: $semester") }
        }
    }

    /**
     * Prepares the list of MultipartBody.Part for upload, all under the 'files' key.
     * Returns null if any file fails preparation.
     */
    private fun prepareFileParts(context: Context, items: List<UploadItemState>): List<MultipartBody.Part>? {
        val fileParts = mutableListOf<MultipartBody.Part>()
        var preparationFailed = false
        val partKeyName = "files" // The single key for all files

        items.forEach { item ->
            if (item.fileUri == null) {
                Log.e("UploadViewModel", "Skipping item preparation: Sem ${item.semester} - Missing URI")
                updateItemStatus(item.semester, UploadStatus.ERROR, 0f, "Missing file data")
                preparationFailed = true
                return@forEach // Continue to next item
            }

            try {
                val progressListener = createProgressListener(item.semester)
                val fileRequestBody = ProgressRequestBody(
                    context = context,
                    contentResolver = context.contentResolver,
                    fileUri = item.fileUri,
                    listener = progressListener
                )
                // *** MODIFIED: Use the fixed partKeyName "files" for every file part ***
                val filePart = MultipartBody.Part.createFormData(
                    partKeyName, // Use the fixed key "files" here
                    item.fileName ?: "unknown_${item.semester}", // Keep original filename
                    fileRequestBody
                )
                fileParts.add(filePart)
                updateItemStatus(item.semester, UploadStatus.UPLOADING, 0f, null) // Set status to uploading
            } catch (e: Exception) {
                Log.e("UploadViewModel", "Error creating RequestBody/Part for Sem ${item.semester}", e)
                updateItemStatus(item.semester, UploadStatus.ERROR, 0f, "File prep error: ${e.message?.take(50)}")
                preparationFailed = true
            }
        }
        // Return the list of parts (all keyed as "files") or null if any failed
        return if (preparationFailed) null else fileParts
    }


    private suspend fun handleSuccessfulResponse(responseBody: UploadResponse): Boolean {
        Log.i("UploadViewModel", "Upload successful (API level): ${responseBody.message}")

        // Mark successfully uploaded items
        _uiState.value.uploadItems.filter { it.status == UploadStatus.UPLOADING }.forEach {
            updateItemStatus(it.semester, UploadStatus.SUCCESS, 1f, null)
        }

        // Check the specific status field and if the data list is present and not empty
        if (responseBody.ltpLoadStatus == "success" && !responseBody.ltpData.isNullOrEmpty()) {

            // The ltpData is already parsed by Retrofit/Gson into List<SemesterLtpData>
            val semesterLtpDataList = responseBody.ltpData

            _uiState.update {
                it.copy(
                    overallUploadMessage = responseBody.message + " (LTP Data Ready)",
                    showLtpDialog = true,
                    // Store the parsed List<SemesterLtpData> directly
                    ltpDataForNav = semesterLtpDataList // REQUIRES UploadScreenState UPDATE
                )
            }
            Log.i("UploadViewModel", "LTP Semester data processed successfully.")
            return true // Indicate full success (upload + LTP processing)

        } else {
            // Handle cases where:
            // 1. ltpLoadStatus is not "success"
            // 2. ltpData is null or empty (even if status was success, data might be missing)
            Log.w("UploadViewModel", "LTP data load status from backend: ${responseBody.ltpLoadStatus}, Data presence: ${responseBody.ltpData != null && responseBody.ltpData.isNotEmpty()}")
            _uiState.update {
                it.copy(
                    // Provide a combined message indicating potential LTP issues
                    overallUploadMessage = "${responseBody.message} (LTP: ${responseBody.ltpErrorDetails ?: responseBody.ltpLoadStatus ?: "Data missing"})",
                    showLtpDialog = false, // Don't show dialog
                    ltpDataForNav = null    // Ensure no leftover data
                )
            }
            return false // Indicate partial success (upload ok, LTP failed/missing)
        }
    }

    private suspend fun handleApiErrorResponse(errorBody: String?, itemsAttempted: List<UploadItemState>) {
        var overallMessage = "Upload failed: Unknown server error"
        val failedItems = itemsAttempted.map { it.semester }.toMutableSet()

        if (!errorBody.isNullOrBlank()) {
            try {
                val errorResponse = withContext(Dispatchers.Default) {
                    gson.fromJson(errorBody, ApiErrorResponse::class.java)
                } ?: throw JsonSyntaxException("Parsed error response is null")

                overallMessage = "Upload failed: ${errorResponse.error}"

                // This part might need adjustment if the error response format changed with the API
                // It currently assumes errors might still reference old field names (e.g., "sem5_file")
//                val failedFieldName = errorResponse.field
//                if (failedFieldName != null) {
//                    // Try mapping back using the old helper function
//                    val failedSemester = itemsAttempted.find { getPartNameForSemester(it.semester) == failedFieldName }?.semester
//                    if (failedSemester != null) {
//                        updateItemStatus(failedSemester, UploadStatus.ERROR, 0f, errorResponse.error)
//                        failedItems.remove(failedSemester)
//                    } else if (failedFieldName == "files") {
//                        // Handle generic 'files' error if backend sends that now
//                        Log.w("UploadViewModel", "Generic 'files' field error: ${errorResponse.error}")
//                        // Mark all items as potentially problematic unless specifically cleared later
//                    }
//                }
//                if (!errorResponse.missing.isNullOrEmpty()){
//                    overallMessage += " (Missing: ${errorResponse.missing.joinToString()})"
//                    errorResponse.missing.forEach { missingKey ->
//                        // Try mapping back using the old helper function
//                        val missingSemester = itemsAttempted.find { getPartNameForSemester(it.semester) == missingKey }?.semester
//                        if (missingSemester != null) {
//                            updateItemStatus(missingSemester, UploadStatus.ERROR, 0f, "Missing file")
//                            failedItems.remove(missingSemester)
//                        } else if (missingKey == "files") {
//                            Log.w("UploadViewModel", "Generic 'files' missing error.")
//                            // Hard to pinpoint which one, might need better backend error reporting
//                        }
//                    }
//                }

            } catch (e: JsonSyntaxException) {
                Log.e("UploadViewModel", "Failed to parse error JSON body: $errorBody", e)
                overallMessage = "Upload failed: Invalid error response from server."
            } catch (e: Exception) {
                Log.e("UploadViewModel", "Error processing error body: $errorBody", e)
                overallMessage = "Upload failed: Could not process server error."
            }
        } else {
            overallMessage = "Upload failed: Server returned an empty error response."
        }

        // Mark any remaining items in the batch as failed generally
        failedItems.forEach { semester ->
            if (_uiState.value.uploadItems.find { it.semester == semester }?.status != UploadStatus.ERROR) {
                updateItemStatus(semester, UploadStatus.ERROR, 0f, "Upload failed (part of batch)")
            }
        }
        _uiState.update { it.copy(overallUploadMessage = overallMessage) }
    }


    private fun createProgressListener(semester: Int): ProgressRequestBody.ProgressListener {
        return object : ProgressRequestBody.ProgressListener {
            override fun onProgressUpdate(percentage: Int) {
                updateItemProgress(semester, percentage / 100f)
            }
            override fun onError(e: Exception) {
                Log.e("UploadViewModel", "ProgressRequestBody Error for Sem $semester", e)
                updateItemStatus(semester, UploadStatus.ERROR, 0f, "File read error: ${e.message?.take(50)}")
            }
        }
    }

    private fun updateItemProgress(semester: Int, progress: Float) {
        _uiState.update { currentState ->
            currentState.copy(
                uploadItems = currentState.uploadItems.map { item ->
                    if (item.semester == semester && item.status == UploadStatus.UPLOADING) {
                        item.copy(progress = progress.coerceIn(0f, 1f))
                    } else { item }
                }
            )
        }
    }


    private fun updateItemStatus(semester: Int, status: UploadStatus, progress: Float, message: String?) {
        _uiState.update { currentState ->
            currentState.copy(
                uploadItems = currentState.uploadItems.map { item ->
                    if (item.semester == semester) {
                        item.copy(
                            status = status,
                            progress = if (status == UploadStatus.UPLOADING || status == UploadStatus.SUCCESS) progress else 0f,
                            errorMessage = message
                        )
                    } else { item }
                }
            )
        }
    }

    private fun getFileName(contentResolver: ContentResolver, uri: Uri): String? {
        var fileName: String? = null
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                cursor.moveToFirst()
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0) {
                    fileName = cursor.getString(nameIndex)
                } else {
                    Log.w("UploadViewModel", "Display name column not found for URI: $uri")
                }
            }
        } catch (e: SecurityException){
            Log.e("UploadViewModel", "SecurityException getting file name from URI: $uri", e)
            fileName = "permission_error"
        } catch (e: Exception) {
            Log.e("UploadViewModel", "Error getting file name from URI: $uri", e)
            fileName = null
        }
        return if (fileName.isNullOrBlank()) "upload_${System.currentTimeMillis()}" else fileName
    }
}
