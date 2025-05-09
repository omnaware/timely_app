// data/models/GeneratePdfRequest.kt
package com.lonecode.data.models

import com.google.gson.annotations.SerializedName

// Represents the structure for a single time slot entry in the request JSON
// Note: This needs to match the structure you showed in your Postman request body exactly
data class RequestSlotEntry(
    // For Theory:
    @SerializedName("batch") val batch: String? = null, // Should be "All" for Theory
    @SerializedName("lecture_type") val lectureType: String? = null, // "Theory" or "Recess"
    @SerializedName("professor") val professor: String? = null,
    @SerializedName("subject") val subject: String? = null,
    // For Practical:
    @SerializedName("batch1") val batch1: RequestSlotEntry? = null, // Recursive structure for practical batches
    @SerializedName("batch2") val batch2: RequestSlotEntry? = null
    // Add other fields like 'room' if they are in your JSON structure and needed by backend PDF generator
    // @SerializedName("room") val room: String? = null
)

// Represents the data for a single day in the request JSON (mapping time slot string to entry)
data class RequestDayData(
    // Keys are time slot strings (e.g., "10:30-11:30")
    // Values are RequestSlotEntry or map of RequestSlotEntry (for practicals)
    // We'll use a map to handle the flexibility (single entry or batch map)
    val slots: Map<String, Any> // Can hold RequestSlotEntry or Map<String, RequestSlotEntry>
)

// Represents the data for a single semester in the request JSON (mapping day name to data)
data class RequestSemesterData(
    // Keys are day names (e.g., "Monday")
    // Values are RequestDayData
    val days: Map<String, RequestDayData>
)

// Represents the overall request body structure
data class GeneratePdfRequest(
    // Keys are semester names (e.g., "Eighth", "Fourth")
    // Values are RequestSemesterData
    @SerializedName("semester_data") val semesterData: Map<String, RequestSemesterData>
)

// --- Note about RequestSlotEntry and RequestDayData ---
// The JSON structure you provided has complex nesting for practicals.
// Example: "10:30-11:30": { "batch1": { ... }, "batch2": { ... } }
// This is hard to map perfectly with simple data classes due to the varying structure
// under the time slot key.
// A simpler approach for the *request* body might be to use a Map<String, Any>
// at the time slot level in RequestDayData and handle the structure dynamically,
// or ensure your backend can accept a slightly flattened structure if possible.
// Based on your provided JSON, a Map<String, Any> for slots might be the most flexible way
// to represent the difference between {"batch": "All", ...} and {"batch1": {...}, "batch2": {...}}
// Let's update RequestDayData to reflect this complexity.

// --- Corrected RequestDayData to handle complex slot structure ---
data class RequestDayDataCorrected(
    val slots: Map<String, Any> // Keys are time slot strings, Values are either RequestSlotEntry (for theory/recess) or Map<String, RequestSlotEntry> (for practical batches)
)

// --- Corrected GeneratePdfRequest to use the corrected day data ---
data class GeneratePdfRequestCorrected(
    @SerializedName("semester_data") val semesterData: Map<String, Map<String, Any>> // Keys are semester names, Values are Map<String, Any> where inner map is Day Name -> Slot Data (which can be complex)
)
// This maps better to the structure: {"Eighth": {"Friday": {"10:30-11:30": {...}, "12:30-13:30": {...}}}}
// The value for each time slot key is what varies in structure.


// We'll use GeneratePdfRequestCorrected as the request body model.