package com.lonecode.upload

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.GsonBuilder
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


class UploadViewModel : ViewModel() { // No ApiService in constructor needed

    private val _uiState = MutableStateFlow(UploadScreenState())
    val uiState: StateFlow<UploadScreenState> = _uiState.asStateFlow()

    // Use your singleton Retrofit instance directly
    private val apiService = RetrofitInstance.api

    // Initialize Gson safely using lazy delegation
    private val gson: Gson by lazy {
        try {
            // Use default Gson for parsing/serialization, pretty printing not needed here
            Gson()
            // If you needed pretty printing elsewhere: GsonBuilder().setPrettyPrinting().create()
        } catch (e: Throwable) {
            Log.e("UploadViewModel", "Error initializing Gson", e)
            Gson() // Fallback
        }
    }

    // Define semester lists (Adjust if Sem 2 is needed for Even)
    private val evenSemesters = listOf(4, 6, 8) // Or listOf(2, 4, 6, 8)
    private val oddSemesters = listOf(3, 5, 7) // Or listOf(1, 3, 5, 7)

    // --- Core Logic Functions ---

    fun updateSemesterType(type: String?) {
        _uiState.update { currentState ->
            if (currentState.isUploadingAll) {
                Log.w("UploadViewModel", "Attempted to change semester type during active upload. Ignoring.")
                return@update currentState
            }
            val semesters = when (type?.lowercase()) { // Use lowercase for comparison
                "even" -> evenSemesters
                "odd" -> oddSemesters
                else -> emptyList()
            }
            // Reset state for the new type
            currentState.copy(
                selectedSemesterType = type,
                uploadItems = semesters.map { UploadItemState(semester = it) }, // Reset items
                isUploadAllEnabled = false,
                isUploadingAll = false,
                overallUploadMessage = null,
                showLtpDialog = false,
                ltpDataForNav = null // Clear temp LTP data
            )
        }
    }

    fun onFileSelected(semester: Int, uri: Uri?, context: Context) {
        if (uri == null) return
        // Use Application context to avoid leaking Activity context if possible,
        // but ContentResolver operations often need the specific context.
        val safeContext = context.applicationContext ?: context
        val fileName = getFileName(safeContext.contentResolver, uri)

        _uiState.update { currentState ->
            val updatedItems = currentState.uploadItems.map { item ->
                if (item.semester == semester) {
                    item.copy(
                        fileUri = uri,
                        fileName = fileName, // Use resolved filename
                        status = UploadStatus.IDLE, // Reset status
                        progress = 0f,
                        errorMessage = null // Clear error on new selection
                    )
                } else { item }
            }
            val allFilesSelected = updatedItems.isNotEmpty() && updatedItems.all { it.fileUri != null }
            currentState.copy(
                uploadItems = updatedItems,
                isUploadAllEnabled = allFilesSelected,
                overallUploadMessage = null // Clear global message
            )
        }
    }

    /** Call this when the confirmation dialog is dismissed without proceeding */
    fun dismissLtpDialog() {
        _uiState.update { it.copy(showLtpDialog = false, ltpDataForNav = null) }
    }

    /** Call this AFTER navigation has been triggered from the dialog's confirm button */
    fun clearLtpDataForNavigation() {
        _uiState.update { it.copy(ltpDataForNav = null) } // Clear temporary data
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

        // Use application context if possible to prevent leaks, ContentResolver needs context though
        val safeContext = context.applicationContext ?: context

        // Reset dialog/temp data, set loading state
        _uiState.update { it.copy(isUploadingAll = true, overallUploadMessage = "Preparing upload...", showLtpDialog = false, ltpDataForNav = null) }

        viewModelScope.launch {
            var overallSuccess = false // Tracks if API call succeeded AND LTP data was handled
            try {
                // 1. Prepare Multipart Parts
                val semPart: RequestBody = semesterType.toRequestBody("text/plain".toMediaTypeOrNull())
                val fileParts = prepareFileParts(safeContext, itemsToUpload) // Pass safe context

                if (fileParts == null) { // Check if preparation failed
                    _uiState.update { it.copy(isUploadingAll = false, overallUploadMessage = "Upload cancelled: File preparation error.") }
                    return@launch
                }

                // 2. Execute API Call
                _uiState.update { it.copy(overallUploadMessage = "Uploading...") }
                Log.i("UploadViewModel", "Executing API call with ${fileParts.size} files for sem '$semesterType'")
                val response = apiService.uploadFiles(semPart, fileParts)

                // 3. Handle Response
                if (response.isSuccessful && response.body() != null) {
                    // Pass response body, returns true if LTP data also processed successfully
                    overallSuccess = handleSuccessfulResponse(response.body()!!)
                } else {
                    // Handle API error (4xx, 5xx)
                    val errorBody = response.errorBody()?.string()
                    Log.e("UploadViewModel", "API Error: ${response.code()}, Body: $errorBody")
                    handleApiErrorResponse(errorBody, itemsToUpload)
                    // overallSuccess remains false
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
                // Final state update after everything
                _uiState.update { currentState ->
                    val finalMessage = if (overallSuccess && currentState.showLtpDialog) {
                        // If success and dialog is shown, keep the success message
                        currentState.overallUploadMessage
                    } else if (!overallSuccess && currentState.overallUploadMessage?.contains("failed", ignoreCase=true) == true) {
                        // If failed and error message already set, keep it
                        currentState.overallUploadMessage
                    } else if (!overallSuccess) {
                        // If failed and no specific message set, provide generic one
                        "Upload process finished with errors."
                    } else {
                        // Fallback for success case where dialog isn't shown (e.g., LTP failed)
                        currentState.overallUploadMessage ?: "Upload finished."
                    }
                    currentState.copy(
                        isUploadingAll = false,
                        // Clear overall message if dialog is shown, otherwise keep final message
                        overallUploadMessage = if(currentState.showLtpDialog) null else finalMessage
                    )
                }
            }
        }
    }

    // --- Helper Functions ---

    /** Maps semester number to the backend part name. */
    private fun getPartNameForSemester(semester: Int): String? {
        return when (semester) {
            // Adjust mapping based on backend expectations
            3 -> "sem3_file"; 4 -> "sem4_file"; 5 -> "sem5_file";
            6 -> "sem6_file"; 7 -> "sem7_file"; 8 -> "sem8_file";
            // Add 1, 2 if needed
            else -> null.also { Log.e("UploadViewModel", "Invalid semester number for part name: $semester") }
        }
    }

    /** Prepares the list of MultipartBody.Part for upload, returns null if any file fails. */
    private fun prepareFileParts(context: Context, items: List<UploadItemState>): List<MultipartBody.Part>? {
        val fileParts = mutableListOf<MultipartBody.Part>()
        var preparationFailed = false

        items.forEach { item ->
            val partName = getPartNameForSemester(item.semester)
            if (item.fileUri == null || partName == null) {
                Log.e("UploadViewModel", "Skipping item preparation: Sem ${item.semester} - Missing URI or Part Name")
                updateItemStatus(item.semester, UploadStatus.ERROR, 0f, "Missing file data")
                preparationFailed = true
                return@forEach // Continue to next item
            }

            try {
                val progressListener = createProgressListener(item.semester)
                // Ensure this constructor matches your ProgressRequestBody class
                val fileRequestBody = ProgressRequestBody(
                    context = context,
                    contentResolver = context.contentResolver, // Pass if needed by PRB
                    fileUri = item.fileUri,
                    listener = progressListener
                )
                val filePart = MultipartBody.Part.createFormData(
                    partName,
                    item.fileName ?: "unknown_${item.semester}", // Saner fallback filename
                    fileRequestBody
                )
                fileParts.add(filePart)
                updateItemStatus(item.semester, UploadStatus.UPLOADING, 0f, null) // Clear previous errors
            } catch (e: Exception) {
                Log.e("UploadViewModel", "Error creating RequestBody/Part for Sem ${item.semester}", e)
                updateItemStatus(item.semester, UploadStatus.ERROR, 0f, "File prep error: ${e.message?.take(50)}") // Short error
                preparationFailed = true
            }
        }
        return if (preparationFailed) null else fileParts
    }


    /** Handles the response when the API call itself was successful (HTTP 2xx). Returns true if LTP data was also valid. */
    private suspend fun handleSuccessfulResponse(responseBody: UploadResponse): Boolean {
        Log.i("UploadViewModel", "Upload successful (API level): ${responseBody.message}")
        // Mark uploading items as successful
        _uiState.value.uploadItems.filter { it.status == UploadStatus.UPLOADING }.forEach {
            updateItemStatus(it.semester, UploadStatus.SUCCESS, 1f, null)
        }

        // Process LTP data for navigation trigger
        if (responseBody.ltpLoadStatus == "success" && responseBody.ltpData != null) {
            // Convert the Map<String, Any> to JsonElement
            val ltpElement = try {
                withContext(Dispatchers.Default) { // Use Default dispatcher for potentially heavy conversion
                    gson.toJsonTree(responseBody.ltpData) // Convert to JsonElement tree
                }
            } catch (e: Exception) {
                Log.e("UploadViewModel", "Error converting received LTP Map to JsonElement", e)
                null
            }

            if (ltpElement != null && ltpElement.isJsonObject) { // Check if it's a valid JSON object structure
                val ltpMapData = responseBody.ltpData
                _uiState.update {
                    it.copy(
                        overallUploadMessage = responseBody.message + " (LTP Data Ready)",
                        showLtpDialog = true, // Signal UI to show confirmation dialog
                        ltpDataForNav = ltpMapData // Store the actual map
                    )
                }
                return true // Indicate full success
            } else {
                Log.e("UploadViewModel", "LTP data received but conversion to JsonElement failed or was not an object.")
                _uiState.update {
                    it.copy(
                        overallUploadMessage = "${responseBody.message} (Error processing LTP data)",
                        showLtpDialog = false, // Don't show dialog if processing failed
                        ltpDataForNav = null
                    )
                }
                return false // Indicate partial success
            }
        } else {
            // Upload API ok, but backend indicated LTP loading failure
            Log.w("UploadViewModel", "LTP data load status from backend: ${responseBody.ltpLoadStatus}")
            _uiState.update {
                it.copy(
                    overallUploadMessage = "${responseBody.message} (LTP: ${responseBody.ltpErrorDetails ?: responseBody.ltpLoadStatus})",
                    showLtpDialog = false, // Don't show dialog
                    ltpDataForNav = null // Ensure no leftover data
                )
            }
            return false // Indicate partial success (upload ok, LTP failed)
        }
    }

    /** Handles parsing and state update for API error responses (HTTP 4xx, 5xx). */
    private suspend fun handleApiErrorResponse(errorBody: String?, itemsAttempted: List<UploadItemState>) {
        var overallMessage = "Upload failed: Unknown server error"
        val failedItems = itemsAttempted.map { it.semester }.toMutableSet() // Track items not specifically marked

        if (!errorBody.isNullOrBlank()) {
            try {
                val errorResponse = withContext(Dispatchers.Default) {
                    gson.fromJson(errorBody, ApiErrorResponse::class.java)
                } ?: throw JsonSyntaxException("Parsed error response is null") // Add null check

                overallMessage = "Upload failed: ${errorResponse.error}"

                // Pinpoint specific item errors
                val failedFieldName = errorResponse.field
                if (failedFieldName != null) {
                    val failedSemester = itemsAttempted.find { getPartNameForSemester(it.semester) == failedFieldName }?.semester
                    if (failedSemester != null) {
                        updateItemStatus(failedSemester, UploadStatus.ERROR, 0f, errorResponse.error)
                        failedItems.remove(failedSemester) // It's handled
                    }
                }
                if (!errorResponse.missing.isNullOrEmpty()){
                    overallMessage += " (Missing: ${errorResponse.missing.joinToString()})"
                    errorResponse.missing.forEach { missingKey ->
                        val missingSemester = itemsAttempted.find { getPartNameForSemester(it.semester) == missingKey }?.semester
                        if (missingSemester != null) {
                            updateItemStatus(missingSemester, UploadStatus.ERROR, 0f, "Missing file")
                            failedItems.remove(missingSemester) // It's handled
                        }
                    }
                }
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
            // Only update if not already marked as error specifically
            if (_uiState.value.uploadItems.find { it.semester == semester }?.status != UploadStatus.ERROR) {
                updateItemStatus(semester, UploadStatus.ERROR, 0f, "Upload failed (part of batch)")
            }
        }
        _uiState.update { it.copy(overallUploadMessage = overallMessage) } // Set the final overall message
    }


    /** Creates a progress listener for a specific semester item. */
    private fun createProgressListener(semester: Int): ProgressRequestBody.ProgressListener {
        return object : ProgressRequestBody.ProgressListener {
            override fun onProgressUpdate(percentage: Int) {
                // Update progress for the specific item
                updateItemProgress(semester, percentage / 100f)
            }
            override fun onError(e: Exception) {
                Log.e("UploadViewModel", "ProgressRequestBody Error for Sem $semester", e)
                // Update the specific item's status and error message
                updateItemStatus(semester, UploadStatus.ERROR, 0f, "File read error: ${e.message?.take(50)}")
            }
        }
    }

    /** Updates only the progress of an item if it's uploading. */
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


    /** Updates the status, progress, and optional error message for a specific item. */
    private fun updateItemStatus(semester: Int, status: UploadStatus, progress: Float, message: String?) {
        _uiState.update { currentState ->
            currentState.copy(
                uploadItems = currentState.uploadItems.map { item ->
                    if (item.semester == semester) {
                        item.copy(
                            status = status,
                            progress = if (status == UploadStatus.UPLOADING || status == UploadStatus.SUCCESS) progress else 0f,
                            errorMessage = message // Set or clear the error message
                        )
                    } else { item }
                }
            )
        }
    }

    /** Safely gets the filename from a content URI. */
    private fun getFileName(contentResolver: ContentResolver, uri: Uri): String? {
        var fileName: String? = null
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                cursor.moveToFirst() // Move to first row
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0) { // Check if column index is valid
                    fileName = cursor.getString(nameIndex)
                } else {
                    Log.w("UploadViewModel", "Display name column not found for URI: $uri")
                }
            }
        } catch (e: SecurityException){
            Log.e("UploadViewModel", "SecurityException getting file name from URI: $uri", e)
            fileName = "permission_error" // Indicate permission issue
        } catch (e: Exception) {
            Log.e("UploadViewModel", "Error getting file name from URI: $uri", e)
            fileName = null // Indicate general error
        }
        // Return the found name or generate a fallback if null/blank
        return if (fileName.isNullOrBlank()) "upload_${System.currentTimeMillis()}" else fileName
    }
}