package com.lonecode.timetable

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import org.burnoutcrew.reorderable.*

fun <T> SnapshotStateList<T>.move(fromIndex: Int, toIndex: Int) {
    if (fromIndex == toIndex) return
    val item = removeAt(fromIndex)
    add(if (toIndex > fromIndex) toIndex - 1 else toIndex, item)
}

//@Composable
//fun TimetableCardList(
//    timetableList: List<TimetableSlotCard>,
//    onEdit: (index: Int) -> Unit,
//    onDelete: (index: Int) -> Unit,
//    onAdd: (index: Int) -> Unit,
//    onMove: (from: Int, to: Int) -> Unit
//) {
//    val mutableTimetableList = remember { mutableStateListOf<TimetableSlotCard>().apply { addAll(timetableList) } }
//
//    val reorderState = rememberReorderableLazyListState(onMove = { from, to ->
//        mutableTimetableList.move(from.index, to.index)
//        onMove(from.index, to.index)
//    })
//
//    LazyColumn(
//        state = reorderState.listState,
//        modifier = Modifier.reorderable(reorderState)
//    ) {
//        itemsIndexed(mutableTimetableList, key = { _, item -> item.id }) { index, slot ->
//            ReorderableItem(state, key = slot.id) { reorderableScope ->
//                TimetableCard(
//                    slot = slot,
//                    onEdit = { onEdit(index) },
//                    onDelete = { onDelete(index) },
//                    onAdd = { onAdd(index) },
//                    onDragStart = { reorderableScope.dragStart(slot.id) },
//                    onDrag = reorderableScope::dragBy,
//                    onDragEnd = reorderableScope::dragEnd,
//                    onDragCancel = reorderableScope::dragCancel
//                )
//            }
//        }
//
//    }
//}
