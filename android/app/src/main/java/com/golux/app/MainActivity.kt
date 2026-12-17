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

/** Signed-in role, persisted so it survives the activity restart a language change causes. */
object Session {
    private lateinit var prefs: android.content.SharedPreferences
    var role by mutableStateOf<Role?>(null)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("golux", Context.MODE_PRIVATE)
        role = prefs.getString("role", null)?.let { runCatching { Role.valueOf(it) }.getOrNull() }
    }

    fun signIn(r: Role) { role = r; prefs.edit().putString("role", r.name).apply() }
    fun signOut() { role = null; prefs.edit().remove("role").apply() }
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
