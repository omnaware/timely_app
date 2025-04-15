package com.lonecode.timetablecard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Check // Import Check icon
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex // Import zIndex


@Composable
fun <T> CustomDropdownMenu(
    modifier: Modifier = Modifier,
    items: List<T>,
    selectedItem: T?,
    onItemSelected: (T) -> Unit,
    placeholder: String = "Select an option",
    itemToString: (T) -> String = { it.toString() },
    cornerRadius: Dp = 12.dp, // Increased default corner radius
    maxDropdownHeight: Dp = 240.dp,

    // Default implementation for dropdown items matching the image style
    dropdownItemContent: @Composable (item: T, isSelected: Boolean) -> Unit = { item, isSelected ->
        val contentColor = if (isSelected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            LocalContentColor.current
        }
        val backgroundColor = if (isSelected) {
            // Light purple background matching the image
            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) // You might want to define this in your theme
        } else {
            Color.Transparent
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(backgroundColor, shape = RoundedCornerShape(30.dp)) // Apply background and shape
                .padding(horizontal = 16.dp, vertical = 12.dp), // Internal padding for the item
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp)) // Space between icon and text
            } else {
                // Add matching space when item is not selected to align text
                Spacer(Modifier.width(28.dp)) // Approx width of Icon + Spacer
            }
            Text(
                text = itemToString(item),
                color = contentColor,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
) {
    var expanded by remember { mutableStateOf(false) }
    var componentSize by remember { mutableStateOf(Size.Zero) }
    val shape = RoundedCornerShape(cornerRadius) // Define shape once

    // Determine the text to display in the anchor box
    val displayText = selectedItem?.let { itemToString(it) } ?: placeholder

    Box(
        modifier = modifier
            .onGloballyPositioned { coordinates ->
                componentSize = coordinates.size.toSize()
            }
    ) {
        // The visible part of the dropdown (the anchor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(shape) // Apply clipping with the defined shape
                .border(
                    width = 1.dp,
                    // Change border color when expanded
                    color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = shape // Use the same shape for the border
                )
                .background(MaterialTheme.colorScheme.surface) // Background respects clip shape
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = displayText,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selectedItem == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface // Dim placeholder
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                contentDescription = if (expanded) "Collapse dropdown" else "Expand dropdown",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // The dropdown menu itself
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .width(with(LocalDensity.current) { componentSize.width.toDp() })
                // Apply rounding and background to the dropdown popup
                .clip(shape) // Use the same corner radius
                .background(MaterialTheme.colorScheme.surface)
                .heightIn(max = maxDropdownHeight),
            offset = DpOffset(x = 0.dp, y = 4.dp) // Small vertical offset from anchor
        ) {
            items.forEach { item ->
                val isSelected = item == selectedItem
                DropdownMenuItem(
                    text = {
                        // Use the provided or default composable for item content
                        dropdownItemContent(item, isSelected)
                    },
                    onClick = {
                        onItemSelected(item)
                        expanded = false
                    },
                    // Remove default padding, handled by dropdownItemContent
                    contentPadding = PaddingValues(0.dp),
                    // Modifiers applied to the DropdownMenuItem container itself (optional)
                    // Background/selection indication is now handled within dropdownItemContent
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp) // Padding *around* each item row
                )
            }
        }
    }
}

// --- Preview ---

//@Preview(showBackground = true, widthDp = 300)
//@Composable
//fun CustomDropdownMenuEnhancedPreview() {
//    val lectureTypes = listOf("Lecture", "Lab", "Seminar", "Workshop", "Tutorial")
//    var selectedType by remember { mutableStateOf<String?>(null) } // Start with null
//
//    MaterialTheme { // Wrap in MaterialTheme for preview
//        Column(
//            modifier = Modifier
//                .fillMaxWidth() // Changed from fillMaxSize for better preview width
//                .padding(16.dp),
//            horizontalAlignment = Alignment.CenterHorizontally,
//            verticalArrangement = Arrangement.spacedBy(20.dp) // Add space between elements
//        ) {
//            Text("Select Lecture Type:", style = MaterialTheme.typography.titleMedium)
//
//            // --- Default Usage ---
//            CustomDropdownMenu(
//                items = lectureTypes,
//                selectedItem = selectedType,
//                onItemSelected = { selectedType = it },
//                placeholder = "Select lecture type",
//                modifier = Modifier.fillMaxWidth(),
//                cornerRadius = 18.dp // Explicitly set if different from default
//            )
//            Text("Selected: ${selectedType ?: "None"}")
//
//
//            // --- Example with initial selection ---
//            var selectedInitial by remember { mutableStateOf(lectureTypes[1]) } // Start with "Lab" selected
//            Text("Initially Selected Example:", style = MaterialTheme.typography.titleMedium)
//            CustomDropdownMenu(
//                items = lectureTypes,
//                selectedItem = selectedInitial,
//                onItemSelected = { selectedInitial = it },
//                placeholder = "Select lecture type",
//                modifier = Modifier.fillMaxWidth()
//            )
//            Text("Selected: $selectedInitial")
//        }
//    }
//}