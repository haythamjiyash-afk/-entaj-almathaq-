package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.example.auth.safeCreateCredentialManager
import com.example.auth.safeGetFirebaseAuth
import com.example.auth.sendEmailVerification
import com.example.auth.signOutUser
import com.example.data.ProductionRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainAppScaffold
import com.example.ui.screens.PendingOrSuspendedScreen
import com.example.ui.theme.ProductionTeamTheme
import com.example.ui.theme.YemeniCrimson
import com.example.ui.viewmodel.ProductionViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ProductionTeamTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val firebaseAuth = remember(context) { safeGetFirebaseAuth(context) }

    if (firebaseAuth == null) {
        AuthScreen(
            firebaseConfigMissing = true,
            onAuthSuccess = {},
        )
        return
    }

    var currentUser by remember(firebaseAuth) { mutableStateOf<FirebaseUser?>(firebaseAuth.currentUser) }

    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            firebaseConfigMissing = false,
            onAuthSuccess = { currentUser = firebaseAuth.currentUser },
        )
    } else {
        key(user.uid) {
            AuthenticatedShell(user = user, firebaseAuth = firebaseAuth)
        }
    }
}

@Composable
private fun AuthenticatedShell(
    user: FirebaseUser,
    firebaseAuth: FirebaseAuth,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { safeCreateCredentialManager(context) }

    val viewModel: ProductionViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ProductionViewModel(
                    repository = ProductionRepository(db, firebaseAuth),
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    currentUserDisplayName = user.displayName.orEmpty(),
                    currentUserEmailVerified = user.isEmailVerified,
                )
            }
        },
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val bootstrapError by viewModel.bootstrapError.collectAsStateWithLifecycle()

    val doSignOut = {
        signOutUser(context = context, credentialManager = credentialManager, scope = scope)
    }

    when (val state = dashboardState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    com.example.ui.components.OfficialLogoImage(
                        size = 104.dp,
                        cornerRadius = 22.dp,
                        borderColor = com.example.ui.theme.HomeCardBorder,
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "إنتاج المذاق",
                        style = MaterialTheme.typography.headlineSmall,
                        color = com.example.ui.theme.HomeDarkText,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "جاري تحميل بيانات إنتاج المذاق...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = com.example.ui.theme.HomeMutedText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    CircularProgressIndicator(
                        color = YemeniCrimson,
                        trackColor = com.example.ui.theme.HomeGold.copy(alpha = 0.35f),
                        strokeWidth = 3.dp,
                    )
                    if (!bootstrapError.isNullOrBlank()) {
                        var verifyMessage by remember { mutableStateOf<String?>(null) }
                        Spacer(Modifier.height(14.dp))
                        val needsEmailVerify = !user.isEmailVerified
                        Text(
                            text = if (needsEmailVerify) {
                                "يرجى تأكيد بريدك الإلكتروني (${user.email}) لتفعيل حسابك والمزامنة السحابية."
                            } else {
                                bootstrapError ?: ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        if (!verifyMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = verifyMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = com.example.ui.theme.HomeDarkText,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (needsEmailVerify) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    sendEmailVerification(context, scope) { msg -> verifyMessage = msg }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = YemeniCrimson),
                            ) {
                                Text("إرسال رابط تأكيد البريد")
                            }
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        try {
                                            user.reload().await()
                                            verifyMessage = if (user.isEmailVerified) {
                                                "تم تأكيد البريد الإلكتروني! أعد الدخول لمتابعة التفعيل."
                                            } else {
                                                "لم يتم تأكيد البريد بعد. افتح الرابط المرسل ثم أعد المحاولة."
                                            }
                                        } catch (_: Exception) {
                                            verifyMessage = "تعذّر تحديث الحالة. تأكد من الاتصال بالإنترنت."
                                        }
                                    }
                                },
                            ) {
                                Text("تحديث الحالة", color = YemeniCrimson)
                            }
                        }
                        TextButton(onClick = doSignOut) { Text("تسجيل الخروج", color = YemeniCrimson) }
                    }
                }
            }
        }

        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    com.example.ui.components.OfficialLogoImage(
                        size = 84.dp,
                        cornerRadius = 18.dp,
                        borderColor = com.example.ui.theme.HomeCardBorder,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = doSignOut) { Text("تسجيل الخروج", color = YemeniCrimson) }
                }
            }
        }

        is UiState.Success -> {
            val data = state.data
            if (!data.currentUser.activeAccount) {
                PendingOrSuspendedScreen(account = data.currentUser, onSignOut = doSignOut)
            } else {
                MainAppScaffold(
                    data = data,
                    viewModel = viewModel,
                    isBusy = isBusy,
                    feedbackMessage = feedbackMessage,
                    onClearFeedback = { viewModel.clearFeedback() },
                    onSignOut = doSignOut,
                )
            }
        }
    }
}
