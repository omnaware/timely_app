package com.lonecode.signup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.with
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lonecode.R
import com.lonecode.input.InputField

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun SignupForm(
    viewModel: SignUpViewModel = viewModel(),
    navController: NavController? // Used for navigating back to login
) {
    val state by viewModel.state // Use 'by' delegate for cleaner access
    val scrollState = rememberScrollState()

    // Navigate back to login on successful signup
    LaunchedEffect(state.signupSuccess) {
        if (state.signupSuccess == true) {
            // Optional: Show a success message via overlay first
            navController?.navigate("login") {
                popUpTo("signup") { inclusive = true } // Remove signup from back stack
            }
            viewModel.onSignupSuccessAcknowledged() // Reset flag
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Account - Step ${state.currentStep} of 2") },
                navigationIcon = {
                    // Show back button only on step 2
                    if (state.currentStep > 1) {
                        IconButton(onClick = viewModel::goToPreviousStep) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues) // Apply padding from Scaffold
                .padding(horizontal = 16.dp) // Add horizontal padding for content
                .verticalScroll(scrollState), // Make content scrollable
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {

            Spacer(Modifier.height(24.dp))

            // Display error message if present
            AnimatedVisibility(visible = state.errorMessage != null) {
                state.errorMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Animated content switching between steps
            AnimatedContent(
                targetState = state.currentStep,
                transitionSpec = {
                    // Slide in from right, slide out to left for forward
                    if (targetState > initialState) {
                        slideInHorizontally { width -> width } + fadeIn() with
                                slideOutHorizontally { width -> -width } + fadeOut()
                    } else {
                        // Slide in from left, slide out to right for backward
                        slideInHorizontally { width -> -width } + fadeIn() with
                                slideOutHorizontally { width -> width } + fadeOut()
                    }.using(SizeTransform(clip = false)) // Prevent clipping during transition
                },
                label = "Step Animation" // Added label for better debugging/tooling
            ) { targetStep ->
                if (targetStep == 1) {
                    Step1Form(state = state, viewModel = viewModel)
                } else {
                    Step2Form(state = state, viewModel = viewModel)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Buttons (Conditionally displayed based on step)
            if (state.currentStep == 1) {
                Button(
                    onClick = viewModel::goToNextStep, // Calls validation internally
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = !state.isLoading, // Disable while loading (though not relevant on step 1)
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Next", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            } else { // Step 2 Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween // Or Arrangement.End if only signup
                ) {
                    Button(
                        onClick = viewModel::signup, // Final signup call
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        enabled = !state.isLoading, // Disable while signing up
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.secondary // More distinct disabled color
                        )
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White, // Or use MaterialTheme.colorScheme.onPrimary
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Signing Up...", fontSize = 16.sp, color = Color.White) // Or MaterialTheme.colorScheme.onPrimary
                        } else {
                            Text("Sign Up", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White) // Or MaterialTheme.colorScheme.onPrimary
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Sign In Link
            Row(modifier = Modifier.padding(bottom = 24.dp)) {
                Text("Already have an account?", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Sign in",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { navController?.navigate("login") }
                )
            }
        } // End Column
    } // End Scaffold
}


// --- Step 1 Form Composable ---
@Composable
private fun Step1Form(state: SignupState, viewModel: SignUpViewModel) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Role Radio Buttons
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            // Use roles from UserRoles object
            listOf(UserRoles.STUDENT, UserRoles.PROFESSOR).forEach { role ->
                Row(
                    modifier = Modifier
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() })
                        { viewModel.onRoleChange(role) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = role == state.role, onClick = { viewModel.onRoleChange(role) },
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Text(role, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Name
        InputField(
            value = state.name, onValueChange = viewModel::onNameChange, hint = "Full Name",
            leadingIcon = R.drawable.ic_profile // Example icon
        )
        Spacer(Modifier.height(10.dp))

        // Email
        InputField(
            value = state.email, onValueChange = viewModel::onEmailChange, hint = "Email Address",
            leadingIcon = R.drawable.ic_email
        )
        Spacer(Modifier.height(10.dp))

        // Password
        InputField(
            value = state.password, onValueChange = viewModel::onPasswordChange, hint = "Password",
            leadingIcon = R.drawable.ic_passs, // Example icon
            isPassword = true
        )
        Spacer(Modifier.height(10.dp))

        // Confirm Password
        InputField(
            value = state.confirmPassword, onValueChange = viewModel::onConfirmPasswordChange, hint = "Confirm Password",
            leadingIcon = R.drawable.ic_passs, // Example icon
            isPassword = true
        )
    }
}

// --- Step 2 Form Composable ---
@OptIn(ExperimentalMaterial3Api::class) // Needed for ExposedDropdownMenuBox
@Composable
private fun Step2Form(state: SignupState, viewModel: SignUpViewModel) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {

        // Department Dropdown (Common to both roles)
        val departments = remember { listOf("COMP", "IT", "AIDS", "MECH", "CIVIL", "EXTC") } // Add/modify departments here
        var expanded by remember { mutableStateOf(false) }
        // Use state.department directly for the TextField value
        // No need for a separate selectedDepartment state variable here

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp) // Add padding consistent with InputField
        ) {
            OutlinedTextField( // Use OutlinedTextField for consistency or BasicTextField if preferred
                value = state.department, // Display the selected department from viewmodel state
                onValueChange = {}, // No direct text input
                readOnly = true,
                label = { Text("Department") },
                placeholder = { Text("Select Department") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(), // Use default dropdown colors
                modifier = Modifier
                    .menuAnchor() // Important: Anchor the dropdown menu to this TextField
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                departments.forEach { departmentOption ->
                    DropdownMenuItem(
                        text = { Text(departmentOption) },
                        onClick = {
                            viewModel.onDepartmentChange(departmentOption) // Update the ViewModel state
                            expanded = false // Close the dropdown
                        }
                    )
                }
            }
        }
        // No Spacer needed here as padding is added to the Box


        // Conditional Fields based on Role
        AnimatedVisibility(visible = state.role == UserRoles.STUDENT) {
            Column {
                // ABC ID (Student)
                InputField(
                    value = state.abcId, onValueChange = viewModel::onAbcIdChange, hint = "ABC ID",
                    leadingIcon = R.drawable.ic_timetable // Example icon
                )
                Spacer(Modifier.height(10.dp))

                // Roll No (Student)
                InputField(
                    value = state.rollNo, onValueChange = viewModel::onRollNoChange, hint = "Roll Number",
                    leadingIcon = R.drawable.ic_profile // Example icon
                )
                Spacer(Modifier.height(10.dp))

                // Semester (Student)
                InputField(
                    value = state.semester, onValueChange = viewModel::onSemesterChange, hint = "Semester (e.g., 1, 2...)",
                    leadingIcon = R.drawable.ic_profile // Example icon
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        AnimatedVisibility(visible = state.role == UserRoles.PROFESSOR) {
            Column {
                // Faculty ID (Professor)
//                InputField(
//                    value = state.facId, onValueChange = viewModel::onFacIdChange, hint = "Faculty ID",
//                    leadingIcon = R.drawable.ic_timetable // Example icon
//                )
//                Spacer(Modifier.height(10.dp))

                // Contact No (Professor)
                InputField(
                    value = state.contactNo, onValueChange = viewModel::onContactNoChange, hint = "Contact Number",
                    leadingIcon = R.drawable.ic_profile // Example icon for phone
                )
                Spacer(Modifier.height(10.dp))

                // Experience (Professor)
                InputField(
                    value = state.experience, onValueChange = viewModel::onExperienceChange, hint = "Experience (Years)",
                    leadingIcon = R.drawable.ic_profile // Example icon for experience
                )
                Spacer(Modifier.height(10.dp))
            }
        }


        // Profile Pic URL (Optional, Common)
        InputField(
            value = state.profilePicUrl, onValueChange = viewModel::onProfilePicUrlChange, hint = "Profile Picture URL (Optional)",
            leadingIcon = R.drawable.ic_profile // Example icon
        )
        // No Spacer needed after the last element usually
    }
}