package com.lonecode.data.models.upload

// In a suitable 'data/models' package (e.g., com.lonecode.data.models.timetable)

import com.google.gson.JsonElement // Use JsonElement for flexible ltp data
import com.google.gson.JsonObject // Or JsonObject if preferred
import com.google.gson.annotations.SerializedName

// --- Request Body ---
data class GenerateTimetableRequest(
    @SerializedName("prompt") val prompt: String,
    // Using JsonElement allows sending the complex nested structure without defining exhaustive Kotlin classes for it.
    // Gson will serialize your LTP data Map/Object correctly into this.
    @SerializedName("ltp") val ltpData: JsonElement
)

// --- Response Body ---
data class GenerateTimetableResponse(
    @SerializedName("message") val message: String,
    @SerializedName("generation_id") val generationId: String,
    // Use a Map where keys are Semester names (String) and values are Day maps
    @SerializedName("generated_timetable") val generatedTimetable: Map<String, Map<String, Map<String, JsonObject>>>?, // Nested Map for Sem -> Day -> Time -> SlotDetails
    @SerializedName("pdf_details") val pdfDetails: Map<String, PdfInfo>? // Map where key is Semester Name
)

data class PdfInfo(
    @SerializedName("pdf_generation_status") val pdfGenerationStatus: String,
    @SerializedName("pdf_upload_status") val pdfUploadStatus: String,
    @SerializedName("pdf_url") val pdfUrl: String? // Nullable if upload failed/skipped
)

// NOTE: The SlotDetails are represented by JsonObject for flexibility,
// as they can contain 'batch' or 'Batch1'/'Batch2'.
// You'll parse this JsonObject later in the UI or helper functions.