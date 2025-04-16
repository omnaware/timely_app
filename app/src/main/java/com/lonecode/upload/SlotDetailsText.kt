package com.lonecode.upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.google.gson.JsonObject

@Composable fun SlotDetailText(details: JsonObject) {
    fun JsonObject.getStringOrDefault(key: String, default: String = "N/A"): String = this.get(key)?.takeIf { it.isJsonPrimitive }?.asString ?: default
    val subject = details.getStringOrDefault("subject")
    val professor = details.getStringOrDefault("professor")
    val lectureType = details.getStringOrDefault("lecture_type")
    val displayText = buildString {
        append(subject)
        if (professor != "N/A" && professor.lowercase() != "recess") append(" (${professor})")
        if (lectureType != "N/A" && lectureType.lowercase() != "recess") append(" - [${lectureType}]")
    }
    Text(displayText, style = MaterialTheme.typography.bodySmall)
}
