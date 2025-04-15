package com.lonecode.input

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonecode.R
import com.lonecode.ui.theme.Primary
import com.lonecode.ui.theme.TextFieldColor


@Composable
fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    leadingIcon: Int,
    isPassword: Boolean = false,
    error: String? = null,
    modifier: Modifier = Modifier
) {
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }

    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    Column(modifier = modifier
        .fillMaxWidth()
        .height(80.dp)) {

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            maxLines = 1,
            singleLine = true,
            placeholder = {
                Text(
                    text = hint,
                    fontSize = 16.sp,
                    fontFamily = FontFamily(Font(R.font.z_publica_sans_)),
                    color = colors.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    modifier = Modifier
                        .width(25.dp)
                        .height(25.dp)
                        .padding(start = 5.dp),
                    painter = painterResource(id = leadingIcon),
                    contentDescription = null,
                    tint = if (isFocused) colors.primary else colors.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (isPassword) {
                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                        Icon(
                            modifier = Modifier
                                .width(22.dp)
                                .height(22.dp)
                                .padding(end = 2.dp),
                            painter = painterResource(id = if (isPasswordVisible) R.drawable.show_pass else R.drawable.hide_pass),
                            contentDescription = "Toggle Password Visibility",
                            tint = colors.onSurfaceVariant
                        )
                    }
                }
            },
            visualTransformation = if (isPassword && !isPasswordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = modifier
                .fillMaxWidth()
                .height(70.dp)
                .padding(vertical = 4.dp)
                .onFocusChanged { isFocused = it.isFocused },
            shape = RoundedCornerShape(15.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                disabledContainerColor = colors.surface,
                focusedIndicatorColor = if (error == null) colors.primary else colors.error,
                unfocusedIndicatorColor = if (error == null) colors.onSurfaceVariant else colors.error,
                focusedTextColor = colors.onSurface,
                unfocusedTextColor = colors.onSurface,
                cursorColor = colors.primary
            ),
            textStyle = TextStyle(
                fontFamily = FontFamily(Font(R.font.z_publica_sans_)),
                fontSize = 16.sp
            )
        )

        error?.let {
            Text(
                text = it,
                color = colors.error,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 8.dp, top = 4.dp)
            )
        }
    }
}

