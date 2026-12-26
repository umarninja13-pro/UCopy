package com.umkt.ucopy.ui.extras

import android.content.Context
import com.umkt.ucopy.R
import com.umkt.ucopy.data.UserPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BuiltInTemplate(val emoji: String, val name: Int, val body: Int)

@Serializable
data class UserTemplate(val name: String, val body: String)

object Templates {
    private const val KEY = "user_templates"
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(UserTemplate.serializer())

    val builtIn = listOf(
        BuiltInTemplate("📔", R.string.tpl_daily, R.string.tpl_daily_body),
        BuiltInTemplate("📋", R.string.tpl_meeting, R.string.tpl_meeting_body),
        BuiltInTemplate("📅", R.string.tpl_weekly, R.string.tpl_weekly_body),
        BuiltInTemplate("🚀", R.string.tpl_project, R.string.tpl_project_body),
        BuiltInTemplate("📚", R.string.tpl_study, R.string.tpl_study_body),
        BuiltInTemplate("🛒", R.string.tpl_shopping, R.string.tpl_shopping_body),
        BuiltInTemplate("🐛", R.string.tpl_bug, R.string.tpl_bug_body),
        BuiltInTemplate("✈️", R.string.tpl_trip, R.string.tpl_trip_body)
    )

    fun fill(body: String): String {
        val now = Date()
        return body
            .replace("{date}", DateFormat.getDateInstance(DateFormat.LONG).format(now))
            .replace("{time}", DateFormat.getTimeInstance(DateFormat.SHORT).format(now))
            .replace("{weekday}", SimpleDateFormat("EEEE", Locale.getDefault()).format(now))
    }

    fun loadUser(context: Context): List<UserTemplate> = try {
        val raw = UserPreferences(context.applicationContext).getString(KEY, "")
        if (raw.isBlank()) emptyList() else json.decodeFromString(serializer, raw)
    } catch (e: Exception) {
        emptyList()
    }

    fun saveUser(context: Context, list: List<UserTemplate>) {
        UserPreferences(context.applicationContext).putString(KEY, json.encodeToString(serializer, list))
    }
}
