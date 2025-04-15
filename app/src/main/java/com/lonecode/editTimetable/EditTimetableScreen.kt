package com.lonecode.editTimetable

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lonecode.timetablecard.TimetableScreenMain

@Composable
fun EditTimetableScreen(){
    Scaffold {
        innerpadding ->
        TimetableScreenMain(modifier = Modifier.padding(innerpadding))
    }
}