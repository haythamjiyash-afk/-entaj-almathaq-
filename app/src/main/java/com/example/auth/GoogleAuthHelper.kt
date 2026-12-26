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
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val MISSING_FIREBASE_CONFIG_MESSAGE =
    "إعدادات Firebase (ملف app/google-services.json) غير مضمّنة في هذه النسخة من التطبيق. أضف الملف عبر GitHub Secret باسم GOOGLE_SERVICES_JSON ثم أعد بناء ملف APK لتفعيل تسجيل الدخول والمزامنة السحابية."

fun hasFirebaseConfig(context: Context): Boolean {
    val resId = context.resources.getIdentifier("google_app_id", "string", context.packageName)
    if (resId == 0) return false
    return try {
        context.getString(resId).isNotBlank()
    } catch (_: Exception) {
        false
    }
}

fun safeGetFirebaseAuth(context: Context): FirebaseAuth? = try {
    val appContext = context.applicationContext
    if (!hasFirebaseConfig(appContext)) {
        Log.e("Auth", "Firebase google_app_id resource missing from APK")
        null
    } else {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            Firebase.auth
        } else {
            null
        }
    }
} catch (e: Exception) {
    Log.e("Auth", "Firebase initialization unavailable: ${e.message}", e)
    null
}

fun safeCreateCredentialManager(context: Context): CredentialManager? = try {
    CredentialManager.create(context)
} catch (e: Exception) {
    Log.w("Auth", "CredentialManager unavailable on this device: ${e.message}", e)
    null
}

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
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
) {
    val auth = safeGetFirebaseAuth(context) ?: run {
        onUnauthenticated()
        return
    }
    if (auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    if (credentialManager == null) {
        onUnauthenticated()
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
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: NoCredentialException) {
            onUnauthenticated()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit,
) {
    val auth = safeGetFirebaseAuth(context) ?: run {
        onAuthError(MISSING_FIREBASE_CONFIG_MESSAGE)
        return
    }
    if (credentialManager == null) {
        onAuthError("خدمة تسجيل الدخول عبر Google غير مدعومة أو غير متوفرة على هذا الجهاز.")
        return
    }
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
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("نوع بيانات الاعتماد غير مدعوم.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials available: ${e.message}", e)
            onAuthError("لا يوجد حساب Google متاح على هذا الجهاز. أضف حساب Google من إعدادات الجهاز أو سجّل الدخول بالبريد الإلكتروني.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "فشل تسجيل الدخول باستخدام Google.")
        }
    }
}

fun signOutUser(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                try {
                    safeGetFirebaseAuth(context)?.signOut()
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to sign out: ${e.message}")
                }
                onSignOutComplete()
            }
        }
    }
}

fun signInWithEmail(
    context: Context,
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    val auth = safeGetFirebaseAuth(context) ?: run {
        onAuthError(MISSING_FIREBASE_CONFIG_MESSAGE)
        return
    }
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
            auth.signInWithEmailAndPassword(cleanEmail, password).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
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
    context: Context,
    email: String,
    scope: CoroutineScope,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val auth = safeGetFirebaseAuth(context) ?: run {
        onError(MISSING_FIREBASE_CONFIG_MESSAGE)
        return
    }
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onError("يرجى إدخال بريد إلكتروني صحيح لاستعادة كلمة المرور.")
        return
    }
    scope.launch {
        try {
            auth.sendPasswordResetEmail(cleanEmail).await()
            onSuccess("تم إرسال رابط إعادة تعيين كلمة المرور إلى ($cleanEmail). تحقق من بريدك الإلكتروني أو مجلد الرسائل غير المرغوب فيها.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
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

fun sendEmailVerification(
    context: Context,
    scope: CoroutineScope,
    onResult: (String) -> Unit,
) {
    val auth = safeGetFirebaseAuth(context) ?: run {
        onResult(MISSING_FIREBASE_CONFIG_MESSAGE)
        return
    }
    val user = auth.currentUser ?: run {
        onResult("يرجى تسجيل الدخول أولاً.")
        return
    }
    scope.launch {
        try {
            user.sendEmailVerification().await()
            onResult("تم إرسال رابط تأكيد البريد الإلكتروني إلى (${user.email}). بعد فتح الرابط اضغط «تحديث الحالة».")
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            val msg = if (e.errorCode == "ERROR_TOO_MANY_REQUESTS") {
                "تم إرسال عدة رسائل مؤخراً. يرجى الانتظار قليلاً ثم المحاولة مرة أخرى."
            } else {
                e.localizedMessage ?: "تعذّر إرسال رابط التأكيد."
            }
            onResult(msg)
        } catch (e: Exception) {
            Log.w("Auth", "Email verification send failed", e)
            onResult("تعذّر الاتصال بالخادم لإرسال رابط التأكيد.")
        }
    }
}
