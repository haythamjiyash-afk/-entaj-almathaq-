package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.MISSING_FIREBASE_CONFIG_MESSAGE
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.safeCreateCredentialManager
import com.example.auth.sendPasswordReset
import com.example.auth.signInWithEmail
import com.example.data.AccountStatus
import com.example.data.UserAccount
import com.example.ui.components.OfficialLogoImage
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.GoldenAmberContainer
import com.example.ui.theme.GoldenAmberDark
import com.example.ui.theme.LoginBurgundy
import com.example.ui.theme.LoginBurgundyDeep
import com.example.ui.theme.LoginCardCream
import com.example.ui.theme.LoginDarkInk
import com.example.ui.theme.LoginInputBorder
import com.example.ui.theme.LoginLogoCream
import com.example.ui.theme.LoginMutedBrown
import com.example.ui.theme.LoginOverlayBottom
import com.example.ui.theme.LoginOverlayMid
import com.example.ui.theme.LoginOverlayTop
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusFailBg
import com.example.ui.theme.TajawalFontFamily

@Composable
fun AuthScreen(
    firebaseConfigMissing: Boolean = false,
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val credentialManager = remember(context) { safeCreateCredentialManager(context) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isEmailLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember(firebaseConfigMissing) {
        mutableStateOf<String?>(if (firebaseConfigMissing) MISSING_FIREBASE_CONFIG_MESSAGE else null)
    }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var isResetLoading by remember { mutableStateOf(false) }
    var resetError by remember { mutableStateOf<String?>(null) }

    val isBusy = isEmailLoading || isGoogleLoading

    LaunchedEffect(firebaseConfigMissing) {
        if (!firebaseConfigMissing) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
            )
        }
    }

    val submitEmailLogin: () -> Unit = {
        keyboardController?.hide()
        focusManager.clearFocus()
        if (!isBusy) {
            isEmailLoading = true
            errorMessage = null
            signInWithEmail(
                context = context,
                email = email,
                password = password,
                scope = scope,
                onAuthSuccess = {
                    isEmailLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isEmailLoading = false
                    errorMessage = msg
                },
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen blurred warm kitchen photograph (pre-blurred for API 24-37 consistency)
        Image(
            painter = painterResource(id = R.drawable.img_login_bg_blurred),
            contentDescription = stringResource(id = R.string.login_cd_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle warm hospitality gradient overlay for high contrast across header & footer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to LoginOverlayTop,
                        0.38f to LoginOverlayMid,
                        0.72f to LoginOverlayMid.copy(alpha = 0.55f),
                        1.0f to LoginOverlayBottom,
                    )
                ),
        )

        // Foreground scrollable RTL layout respecting safe areas and soft keyboard
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top balance spacer to center content comfortably on taller screens
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header: Cream rounded-square card framing the official logo
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = LoginLogoCream,
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.78f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(116.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(PureWhite),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_logo),
                            contentDescription = stringResource(id = R.string.login_cd_logo),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Dark bold tagline directly below logo card with soft light shadow
                Text(
                    text = stringResource(id = R.string.login_tagline),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        lineHeight = 22.sp,
                        shadow = Shadow(
                            color = PureWhite.copy(alpha = 0.90f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 6f,
                        ),
                    ),
                    color = LoginDarkInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Main Login Card (email login only — no tabs or account switcher)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = LoginCardCream,
                    border = BorderStroke(1.2.dp, PureWhite.copy(alpha = 0.75f)),
                    shadowElevation = 16.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(id = R.string.login_heading),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                            ),
                            color = LoginDarkInk,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        // Email Input (white bg, rounded-xl, mail icon on the right in RTL)
                        OutlinedTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                if (errorMessage != null) errorMessage = null
                            },
                            singleLine = true,
                            enabled = !isBusy,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = TajawalFontFamily,
                                fontSize = 15.sp,
                                color = LoginDarkInk,
                            ),
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.login_email_placeholder),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 12.5.sp,
                                    ),
                                    color = LoginMutedBrown,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Email,
                                    contentDescription = stringResource(id = R.string.login_cd_email_icon),
                                    tint = LoginMutedBrown,
                                    modifier = Modifier.size(22.dp),
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = PureWhite,
                                unfocusedContainerColor = PureWhite,
                                disabledContainerColor = PureWhite.copy(alpha = 0.72f),
                                focusedBorderColor = LoginBurgundy,
                                unfocusedBorderColor = LoginInputBorder,
                                disabledBorderColor = LoginInputBorder.copy(alpha = 0.7f),
                                cursorColor = LoginBurgundy,
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("email_input"),
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Password Input (white bg, rounded-xl, lock icon on right, eye toggle on left in RTL)
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                if (errorMessage != null) errorMessage = null
                            },
                            singleLine = true,
                            enabled = !isBusy,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = TajawalFontFamily,
                                fontSize = 15.sp,
                                color = LoginDarkInk,
                            ),
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.login_password_placeholder),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 12.5.sp,
                                    ),
                                    color = LoginMutedBrown,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = stringResource(id = R.string.login_cd_lock_icon),
                                    tint = LoginMutedBrown,
                                    modifier = Modifier.size(22.dp),
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.testTag("password_visibility_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Outlined.VisibilityOff
                                        } else {
                                            Icons.Outlined.Visibility
                                        },
                                        contentDescription = stringResource(
                                            id = if (passwordVisible) {
                                                R.string.login_cd_hide_password
                                            } else {
                                                R.string.login_cd_show_password
                                            }
                                        ),
                                        tint = LoginMutedBrown,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = PureWhite,
                                unfocusedContainerColor = PureWhite,
                                disabledContainerColor = PureWhite.copy(alpha = 0.72f),
                                focusedBorderColor = LoginBurgundy,
                                unfocusedBorderColor = LoginInputBorder,
                                disabledBorderColor = LoginInputBorder.copy(alpha = 0.7f),
                                cursorColor = LoginBurgundy,
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { submitEmailLogin() },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("password_input"),
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Subtle Forgot Password trigger aligned cleanly in RTL
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = {
                                    resetEmail = email
                                    resetError = null
                                    showResetDialog = true
                                },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("forgot_password_button"),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.login_forgot_password),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = LoginBurgundy,
                                )
                            }
                        }

                        if (!infoMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = com.example.ui.theme.StatusPassBg,
                                border = BorderStroke(1.dp, com.example.ui.theme.StatusPass.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = infoMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = com.example.ui.theme.StatusPass,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusFailBg,
                                border = BorderStroke(1.dp, StatusFail.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = TajawalFontFamily,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = StatusFail,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Full-width Primary Action Button (bg #781220, rounded-xl, bold white text)
                        Button(
                            onClick = submitEmailLogin,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LoginBurgundy,
                                contentColor = PureWhite,
                                disabledContainerColor = LoginBurgundyDeep.copy(alpha = 0.65f),
                                disabledContentColor = PureWhite.copy(alpha = 0.85f),
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    ambientColor = LoginBurgundyDeep,
                                    spotColor = LoginBurgundyDeep,
                                )
                                .testTag("login_submit_button"),
                        ) {
                            if (isEmailLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = PureWhite,
                                    strokeWidth = 2.4.dp,
                                )
                            } else {
                                Text(
                                    text = stringResource(id = R.string.login_submit_button),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                    ),
                                    color = PureWhite,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Subtle preserved Google Sign-In option outside the main card so existing
                // verified-email Firestore RBAC access remains uninterrupted.
                TextButton(
                    onClick = {
                        if (!isBusy) {
                            isGoogleLoading = true
                            errorMessage = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isGoogleLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isGoogleLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isGoogleLoading = false
                                },
                            )
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("google_sign_in_button"),
                ) {
                    if (isGoogleLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = PureWhite,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = PureWhite.copy(alpha = 0.92f),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.login_google_fallback),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.65f),
                                        offset = Offset(0f, 1.5f),
                                        blurRadius = 6f,
                                    ),
                                ),
                                color = PureWhite.copy(alpha = 0.95f),
                            )
                        }
                    }
                }
            }

            // Footer: Centered white text with subtle shadow at the bottom
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val footerShadow = Shadow(
                    color = Color.Black.copy(alpha = 0.80f),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 8f,
                )
                Text(
                    text = stringResource(id = R.string.login_footer_line_1),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        shadow = footerShadow,
                    ),
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(id = R.string.login_footer_line_2),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = TajawalFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        shadow = footerShadow,
                    ),
                    color = PureWhite.copy(alpha = 0.94f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { if (!isResetLoading) showResetDialog = false },
            containerColor = LoginCardCream,
            title = {
                Text(
                    text = stringResource(id = R.string.login_reset_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = LoginDarkInk,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(id = R.string.login_reset_message),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily),
                        color = LoginMutedBrown,
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = {
                            resetEmail = it
                            if (resetError != null) resetError = null
                        },
                        singleLine = true,
                        enabled = !isResetLoading,
                        placeholder = {
                            Text(
                                text = stringResource(id = R.string.login_email_placeholder),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily),
                                color = LoginMutedBrown,
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.Email, contentDescription = null, tint = LoginMutedBrown)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = PureWhite,
                            unfocusedContainerColor = PureWhite,
                            focusedBorderColor = LoginBurgundy,
                            unfocusedBorderColor = LoginInputBorder,
                            cursorColor = LoginBurgundy,
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth().testTag("reset_email_input"),
                    )
                    if (!resetError.isNullOrBlank()) {
                        Text(
                            text = resetError ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = TajawalFontFamily),
                            color = StatusFail,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isResetLoading = true
                        resetError = null
                        sendPasswordReset(
                            context = context,
                            email = resetEmail,
                            scope = scope,
                            onSuccess = { msg ->
                                isResetLoading = false
                                showResetDialog = false
                                errorMessage = null
                                infoMessage = msg
                            },
                            onError = { err ->
                                isResetLoading = false
                                resetError = err
                            },
                        )
                    },
                    enabled = !isResetLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = LoginBurgundy),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("reset_send_button"),
                ) {
                    if (isResetLoading) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = PureWhite, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = stringResource(id = R.string.login_reset_send),
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    enabled = !isResetLoading,
                ) {
                    Text(
                        text = stringResource(id = R.string.login_reset_cancel),
                        fontFamily = CairoFontFamily,
                        color = LoginMutedBrown,
                    )
                }
            },
        )
    }
}

@Composable
fun PendingOrSuspendedScreen(
    account: UserAccount,
    onSignOut: () -> Unit,
) {
    val isPending = account.statusEnum == AccountStatus.PENDING
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                OfficialLogoImage(
                    size = 76.dp,
                    cornerRadius = 14.dp,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (isPending) GoldenAmberContainer else StatusFailBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPending) Icons.Default.HourglassTop else Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = if (isPending) GoldenAmberDark else StatusFail,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (isPending) "حسابك بانتظار التفعيل" else "تم إيقاف هذا الحساب",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isPending) {
                        "مرحباً ${account.displayName}، تم استلام طلب الدخول بالبريد (${account.email}). يرجى التواصل مع مدير النظام لتحديد دورك وربط أقسامك قبل الوصول إلى البيانات."
                    } else {
                        "تم إيقاف حسابك (${account.email}) مؤقتاً من قِبل الإدارة. لا تُحذف أي بيانات أو تقييمات تاريخية، ويمكن إعادة التفعيل في أي وقت."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pending_sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "تسجيل الخروج")
                    Spacer(Modifier.width(8.dp))
                    Text("تسجيل الخروج", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
