package com.lonecode.timetable

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import org.burnoutcrew.reorderable.ReorderableLazyListState
import org.burnoutcrew.reorderable.detectReorderAfterLongPress

fun Modifier.dragHandle(state: ReorderableLazyListState): Modifier = pointerInput(state) {
    detectReorderAfterLongPress(state)
}

