package com.golux.app

import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import com.golux.app.core.GoluxStore
import com.golux.app.core.Role
import com.golux.app.ui.RootScreen
import com.golux.app.ui.theme.GoluxTheme

class GoluxApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Session.init(this)
    }
}

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { GoluxTheme { RootScreen() } }
    }
}

/**
 * Signed-in account (role + Golux ID), persisted so it survives the activity restart a
 * language change causes. Demo data lives in memory, so after a process restart an account
 * registered in that run no longer exists and [RootScreen] falls back to the login page.
 */
object Session {
    private lateinit var prefs: android.content.SharedPreferences
    var role by mutableStateOf<Role?>(null)
        private set
    var accountId by mutableStateOf<String?>(null)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("golux", Context.MODE_PRIVATE)
        role = prefs.getString("role", null)?.let { runCatching { Role.valueOf(it) }.getOrNull() }
        accountId = prefs.getString("account", null)
        val r = role
        if (r != null) GoluxStore.activate(r, accountId ?: GoluxStore.demoAccount(r).id.also { accountId = it })
    }

    fun signIn(r: Role, id: String = GoluxStore.demoAccount(r).id) {
        GoluxStore.activate(r, id)
        role = r; accountId = id
        if (::prefs.isInitialized) prefs.edit().putString("role", r.name).putString("account", id).apply()
    }

    fun signOut() {
        role = null; accountId = null
        if (::prefs.isInitialized) prefs.edit().remove("role").remove("account").apply()
    }
}

/** Supported languages. Uses Android's native per-app language API (AppCompat backport). */
enum class AppLanguage(val tag: String, val label: String) {
    ZH("zh-CN", "中文"), EN("en", "English"), MS("ms", "Bahasa Melayu");

    companion object {
        fun current(): AppLanguage {
            val tag = AppCompatDelegate.getApplicationLocales()[0]?.language
                ?: java.util.Locale.getDefault().language
            return entries.firstOrNull { it.tag.startsWith(tag) } ?: EN
        }

        fun set(lang: AppLanguage) =
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang.tag))
    }
}
