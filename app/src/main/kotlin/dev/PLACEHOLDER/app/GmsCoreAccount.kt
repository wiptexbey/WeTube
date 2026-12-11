package dev.PLACEHOLDER.app

import android.accounts.Account
import android.accounts.AccountManager
import android.accounts.AccountManagerCallback
import android.accounts.AccountManagerFuture
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val GMS_CORE_RELEASES = "https://github.com/ReVanced/GmsCore/releases"
private const val PACKAGE = "app.revanced.android.gms"
private const val ACCOUNT_TYPE = "app.revanced"
// Native account endpoints use the YouTube scope, independently of the public Data API.
private const val TOKEN_TYPE = "oauth2:http://gdata.youtube.com"

internal class GmsCoreAccount(private val context: Context) {
    private val manager = AccountManager.get(context)

    fun available(): Boolean = runCatching {
        context.packageManager.getApplicationInfo(PACKAGE, 0).enabled && manager.authenticatorTypes
            .singleOrNull { it.type == ACCOUNT_TYPE }?.packageName == PACKAGE
    }.getOrDefault(false)

    fun serviceStatus(): GmsServiceStatus {
        val application = runCatching { context.packageManager.getApplicationInfo(PACKAGE, 0) }.getOrNull()
        val ready = application?.enabled == true && available()
        val issue = when {
            application == null -> "ReVanced microG bu Android profilinde bulunamadı. Resmi sürümü kurup WeTube’a dön."
            !application.enabled -> "microG devre dışı. Android uygulama ayarlarından etkinleştirip tekrar kontrol et."
            !ready -> "microG kurulu, ancak hesap hizmeti Android’de görünmüyor. microG’yi bir kez aç, güncelliğini kontrol et; gerekirse telefonu yeniden başlat."
            else -> null
        }
        return GmsServiceStatus(application != null, ready, issue,
            if (ready) runCatching { knownAccounts(true) }.getOrDefault(emptyList()) else emptyList(),
            ready && notificationsBlocked())
    }

    fun knownAccounts(installed: Boolean = available()): List<String> = if (installed) manager.getAccountsByType(ACCOUNT_TYPE)
        .map { it.name }.distinct().sorted() else emptyList()

    fun selectedAccount(name: String): Intent {
        require(name in knownAccounts())
        return Intent().putExtra(AccountManager.KEY_ACCOUNT_NAME, name).putExtra(AccountManager.KEY_ACCOUNT_TYPE, ACCOUNT_TYPE)
    }

    fun chooseAccount(): Intent = AccountManager.newChooseAccountIntent(
        null, null, arrayOf(ACCOUNT_TYPE), null, TOKEN_TYPE, null, null,
    )

    fun notificationsBlocked(): Boolean = Build.VERSION.SDK_INT >= 33 &&
        context.packageManager.checkPermission(android.Manifest.permission.POST_NOTIFICATIONS, PACKAGE) !=
        PackageManager.PERMISSION_GRANTED

    fun settings(): Intent {
        val preferences = Intent(Intent.ACTION_APPLICATION_PREFERENCES).setPackage(PACKAGE)
        return if (preferences.resolveActivity(context.packageManager) != null) preferences
        else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$PACKAGE"))
    }

    fun notificationSettings(): Intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, PACKAGE)

    suspend fun signIn(selection: Intent?, activity: Activity): Pair<String, String> {
        check(available())
        val name = selection?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        check(gmsAccountMatches(selection?.getStringExtra(AccountManager.KEY_ACCOUNT_TYPE), name))
        val account = Account(requireNotNull(name), ACCOUNT_TYPE)
        // AccountManager keeps this request alive through consent and returns its actual token.
        val result = withTimeoutOrNull(120_000) { requestToken(account, activity) }
            ?: throw GmsCoreNoResponse()
        val token = verifiedToken(result, account.name) ?: throw GmsCoreConsentUnavailable()
        return account.name to token
    }

    suspend fun token(account: String): String? {
        if (!available()) return null
        return verifiedToken(requestToken(Account(account, ACCOUNT_TYPE)), account)
    }

    private suspend fun requestToken(account: Account, activity: Activity? = null): Bundle = withContext(Dispatchers.Main) {
        await { callback ->
            if (activity == null) manager.getAuthToken(account, TOKEN_TYPE, null, false, callback, null)
            else {
                check(!activity.isFinishing && !activity.isDestroyed)
                manager.getAuthToken(account, TOKEN_TYPE, null, activity, callback, null)
            }
        }
    }

    private fun verifiedToken(result: Bundle, account: String): String? {
        if (!gmsAccountMatches(result.getString(AccountManager.KEY_ACCOUNT_TYPE),
                result.getString(AccountManager.KEY_ACCOUNT_NAME), account)
        ) return null
        return result.getString(AccountManager.KEY_AUTHTOKEN)?.takeIf(String::isNotBlank)
    }

    fun invalidate(token: String) {
        if (available()) manager.invalidateAuthToken(ACCOUNT_TYPE, token)
    }

    private suspend fun await(start: (AccountManagerCallback<Bundle>) -> AccountManagerFuture<Bundle>): Bundle =
        suspendCancellableCoroutine { continuation ->
            val pending = start { result ->
                runCatching { result.result }.fold(
                    { continuation.resumeWith(Result.success(it)) },
                    { continuation.resumeWithException(it) },
                )
            }
            continuation.invokeOnCancellation { pending.cancel(true) }
        }
}

internal class GmsCoreNoResponse : Exception()
internal class GmsCoreConsentUnavailable : Exception()

internal fun gmsAuthErrorMessage(detail: String?): String = when {
    detail?.contains("UNREGISTERED_ON_API_CONSOLE", ignoreCase = true) == true ||
        detail?.contains("not registered to use OAuth", ignoreCase = true) == true ->
        "Hesap hizmeti WeTube’un paket ve imza kaydını kabul etmedi. Bu uygulama kaydı sorunu microG’yi yeniden kurarak çözülmez."
    detail?.contains("BadAuthentication", ignoreCase = true) == true ||
        detail?.contains("NeedsBrowser", ignoreCase = true) == true ->
        "microG hesabında yeniden doğrulama gerekiyor. Doğrulamayı microG içinde tamamla."
    else -> "GmsCore geçerli bir yetkilendirme yanıtı veremedi. Hesap seçimi tamamlanmış olsa da erişim izni alınamadı."
}

internal fun gmsAccountMatches(type: String?, name: String?, expected: String? = null): Boolean =
    type == ACCOUNT_TYPE && !name.isNullOrBlank() && (expected == null || name == expected)

internal data class GmsServiceStatus(val installed: Boolean, val ready: Boolean, val issue: String?,
    val accounts: List<String>, val notificationsBlocked: Boolean)
