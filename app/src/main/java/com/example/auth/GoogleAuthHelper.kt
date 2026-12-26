package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun getDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = getDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit,
) {
    val activity = context.findActivity() ?: run {
        onAuthError("تعذر فتح نافذة تسجيل الدخول حالياً.")
        return
    }
    val clientId = getDefaultWebClientId(context) ?: run {
        onAuthError("إعدادات Google Sign-In غير مكتملة (app/google-services.json مفقود).")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("نوع بيانات الاعتماد غير مدعوم.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "فشل تسجيل الدخول باستخدام Google.")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

fun signInWithEmail(
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onAuthError("يرجى إدخال بريد إلكتروني صحيح.")
        return
    }
    if (password.length < 6) {
        onAuthError("كلمة المرور يجب أن تكون 6 أحرف أو أرقام فأكثر.")
        return
    }

    scope.launch {
        try {
            Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: com.google.firebase.auth.FirebaseAuthException) {
            val message = when (e.errorCode) {
                "ERROR_INVALID_EMAIL" -> "صيغة البريد الإلكتروني غير صحيحة."
                "ERROR_WRONG_PASSWORD",
                "ERROR_INVALID_CREDENTIAL" -> "البريد الإلكتروني أو كلمة المرور غير صحيحة."
                "ERROR_USER_NOT_FOUND" -> "لا يوجد حساب مسجّل بهذا البريد الإلكتروني."
                "ERROR_USER_DISABLED" -> "تم إيقاف هذا الحساب من قِبل الإدارة."
                "ERROR_TOO_MANY_REQUESTS" -> "تم تجاوز عدد المحاولات المسموح به. يرجى المحاولة لاحقاً."
                "ERROR_OPERATION_NOT_ALLOWED" -> "تسجيل الدخول بالبريد وكلمة المرور غير مفعّل في إعدادات Firebase حالياً. يمكنك الدخول عبر حساب Google أدناه."
                else -> e.localizedMessage ?: "تعذّر تسجيل الدخول. يرجى التحقق من البيانات والمحاولة مرة أخرى."
            }
            Log.w("Auth", "Email sign-in failed (${e.errorCode}): ${e.message}")
            onAuthError(message)
        } catch (e: Exception) {
            Log.e("Auth", "Email sign-in unexpected error", e)
            onAuthError("تعذّر الاتصال بالخادم. تأكد من اتصال الإنترنت ثم حاول مجدداً.")
        }
    }
}

fun sendPasswordReset(
    email: String,
    scope: CoroutineScope,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onError("يرجى إدخال بريد إلكتروني صحيح لاستعادة كلمة المرور.")
        return
    }
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            onSuccess("تم إرسال رابط إعادة تعيين كلمة المرور إلى ($cleanEmail). تحقق من بريدك الإلكتروني أو مجلد الرسائل غير المرغوب فيها.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: com.google.firebase.auth.FirebaseAuthException) {
            val message = when (e.errorCode) {
                "ERROR_INVALID_EMAIL" -> "صيغة البريد الإلكتروني غير صحيحة."
                "ERROR_USER_NOT_FOUND" -> "لا يوجد حساب مسجّل بهذا البريد الإلكتروني."
                "ERROR_TOO_MANY_REQUESTS" -> "تم تجاوز عدد المحاولات المسموح به. يرجى المحاولة لاحقاً."
                else -> e.localizedMessage ?: "تعذّر إرسال رابط استعادة كلمة المرور."
            }
            Log.w("Auth", "Password reset failed (${e.errorCode}): ${e.message}")
            onError(message)
        } catch (e: Exception) {
            Log.e("Auth", "Password reset unexpected error", e)
            onError("تعذّر الاتصال بالخادم. تأكد من اتصال الإنترنت ثم حاول مجدداً.")
        }
    }
}


