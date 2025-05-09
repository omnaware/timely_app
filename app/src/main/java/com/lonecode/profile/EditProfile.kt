package com.lonecode.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.with
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun EditableProfileCard(
    userData: UserProfile,
    onCancelClick: () -> Unit,
    onSaveChanges: () -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onDepartmentChange: (String) -> Unit,
    onYearorExpChange: (String) -> Unit,
    onRollNoChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {

//    val user_role_specific = when(userData){
//        is UserProfile.Student -> mapOf( "role" to userData.role, "abcId" to userData.abcId)
//        is UserProfile.Professor -> mapOf( "role" to userData.role, "abcId" to userData.facultyId)
//    }
    val idLabel = when(userData){
        is UserProfile.Student -> "ABC ID"
        is UserProfile.Professor -> "Faculty ID"
    }
    val id = when(userData){
        is UserProfile.Student -> userData.abcId
        is UserProfile.Professor -> userData.facultyId
    }
    val yearlable = when(userData){
        is UserProfile.Student -> "Year"
        is UserProfile.Professor -> "Experience"
    }
    val year_exp = when(userData){
        is UserProfile.Student -> userData.sem
        is UserProfile.Professor -> userData.experiance
    }
    Card (
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Personal Information",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Manage your personal details",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )
                    // Editable TextFields
                    Column {
                        EditableTextField("Full Name", userData.fullName, onValueChange = {
                            onNameChange(it)
                        })
                        EditableTextField("Email", userData.email) {
//                            onEmailChange(it)
                        }
                        EditableTextField("Phone Number", userData.phoneNumber) {
                           onPhoneChange(it)
                        }
                        EditableTextField("Department", userData.department) {
                            onDepartmentChange(it)
                        }
                        EditableTextField("Faculty", userData.faculty) {

                        }
                        EditableTextField(idLabel,id) {

                        }
                        EditableTextField(yearlable,year_exp) {
                            onYearorExpChange(it)
                        }
                        if(userData is UserProfile.Student){
                            EditableTextField("Roll No.",userData.rollno) {
                                onRollNoChange(it)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            OutlinedButton(onClick = onCancelClick) {
                                Text("Cancel")
                            }
                            Button(onClick = { onSaveChanges() }) {
                                Text("Save Changes", color = Color.White)
                            }
                        }
                    }
                }
            }
}
