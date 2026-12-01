package com.monkee.iservplan.data

import android.content.Context
import android.content.SharedPreferences
import com.monkee.iservplan.model.CourseSuggestion
import com.monkee.iservplan.model.Lesson

/**
 * Manages user preferences: saved courses, settings, and discovered courses from IServ.
 */
class PrefsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("iservplan_prefs", Context.MODE_PRIVATE)

    // ── Courses ──────────────────────────────────────────────────────────

    var courses: List<String>
        get() {
            val raw = prefs.getString(KEY_COURSES, "") ?: ""
            return if (raw.isBlank()) emptyList()
            else raw.split(";;").filter { it.isNotBlank() }
        }
        set(value) {
            prefs.edit().putString(KEY_COURSES, value.joinToString(";;")).apply()
        }

    fun addCourse(course: String) {
        val current = courses.toMutableList()
        val trimmed = course.trim()
        if (trimmed.isNotBlank() && trimmed !in current) {
            current.add(trimmed)
            courses = current
        }
    }

    fun removeCourse(course: String) {
        courses = courses.filter { it != course }
    }

    // ── Discovered courses from IServ plan ───────────────────────────────

    var discoveredCourses: List<String>
        get() {
            val raw = prefs.getString(KEY_DISCOVERED, "") ?: ""
            return if (raw.isBlank()) emptyList()
            else raw.split(";;").filter { it.isNotBlank() }
        }
        set(value) {
            prefs.edit().putString(KEY_DISCOVERED, value.distinct().joinToString(";;")).apply()
        }

    var discoveredSuggestionsJson: String
        get() = prefs.getString(KEY_DISCOVERED_RICH, "[]") ?: "[]"
        set(value) {
            prefs.edit().putString(KEY_DISCOVERED_RICH, value).apply()
        }

    fun getCourseSuggestions(): List<CourseSuggestion> {
        val rich = PlanParser.parseCourseSuggestions(discoveredSuggestionsJson)
        if (rich.isNotEmpty()) return rich
        // Fallback to plain discovered course strings
        return discoveredCourses.map { sub ->
            val letters = sub.filter { it.isLetter() }
            CourseSuggestion(
                id = sub,
                subject = sub,
                isLeistungsfach = letters.isNotEmpty() && letters.all { it.isUpperCase() }
            )
        }
    }

    // ── Setup state ──────────────────────────────────────────────────────

    var isSetupComplete: Boolean
        get() = prefs.getBoolean(KEY_SETUP_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_SETUP_DONE, value).apply()

    // ── UI preferences ───────────────────────────────────────────────────

    var darkModeSkin: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()

    var hideNavigation: Boolean
        get() = prefs.getBoolean(KEY_HIDE_NAV, false)
        set(value) = prefs.edit().putBoolean(KEY_HIDE_NAV, value).apply()

    var autoNavigateToPlan: Boolean
        get() = prefs.getBoolean(KEY_AUTO_NAV, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_NAV, value).apply()

    // ── IServ URL ────────────────────────────────────────────────────────

    var iservBaseUrl: String
        get() = prefs.getString(KEY_ISERV_URL, DEFAULT_ISERV_URL) ?: DEFAULT_ISERV_URL
        set(value) = prefs.edit().putString(KEY_ISERV_URL, value).apply()

    // ── Smart School Alarm & Cached Plan ─────────────────────────────────

    var alarmEnabled: Boolean
        get() = prefs.getBoolean(KEY_ALARM_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ALARM_ENABLED, value).apply()

    var alarmLeadMinutes: Int
        get() = prefs.getInt(KEY_ALARM_LEAD_MINUTES, DEFAULT_ALARM_LEAD_MINUTES)
        set(value) = prefs.edit().putInt(KEY_ALARM_LEAD_MINUTES, value.coerceIn(0, 300)).apply()

    var alarmEveningNoticeEnabled: Boolean
        get() = prefs.getBoolean(KEY_ALARM_EVENING_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ALARM_EVENING_ENABLED, value).apply()

    var alarmEveningHour: Int
        get() = prefs.getInt(KEY_ALARM_EVENING_HOUR, DEFAULT_EVENING_HOUR)
        set(value) = prefs.edit().putInt(KEY_ALARM_EVENING_HOUR, value.coerceIn(0, 23)).apply()

    var alarmEveningMinute: Int
        get() = prefs.getInt(KEY_ALARM_EVENING_MINUTE, DEFAULT_EVENING_MINUTE)
        set(value) = prefs.edit().putInt(KEY_ALARM_EVENING_MINUTE, value.coerceIn(0, 59)).apply()

    var breakNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_BREAK_NOTIFICATIONS, false)
        set(value) = prefs.edit().putBoolean(KEY_BREAK_NOTIFICATIONS, value).apply()

    var lastBackgroundSyncMillis: Long
        get() = prefs.getLong(KEY_LAST_BG_SYNC_MILLIS, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_BG_SYNC_MILLIS, value).apply()

    var lastBackgroundSyncStatus: String
        get() = prefs.getString(KEY_LAST_BG_SYNC_STATUS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_BG_SYNC_STATUS, value).apply()

    var cachedWeeklyLessonsJson: String
        get() = prefs.getString(KEY_CACHED_LESSONS, "[]") ?: "[]"
        set(value) = prefs.edit().putString(KEY_CACHED_LESSONS, value).apply()

    var cachedPlanDate: String
        get() = prefs.getString(KEY_CACHED_PLAN_DATE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CACHED_PLAN_DATE, value).apply()

    fun saveWeeklyPlan(lessons: List<Lesson>, planDate: String) {
        prefs.edit()
            .putString(KEY_CACHED_LESSONS, PlanParser.lessonsToJson(lessons))
            .apply {
                if (planDate.isNotBlank()) {
                    putString(KEY_CACHED_PLAN_DATE, planDate)
                }
            }
            .apply()
    }

    fun getCachedWeeklyLessons(): List<Lesson> {
        return PlanParser.parseWeeklyLessons(cachedWeeklyLessonsJson)
    }

    companion object {
        private const val KEY_COURSES = "courses_list"
        private const val KEY_DISCOVERED = "discovered_courses_list"
        private const val KEY_DISCOVERED_RICH = "discovered_suggestions_json"
        private const val KEY_SETUP_DONE = "setup_complete"
        private const val KEY_DARK_MODE = "dark_mode_skin"
        private const val KEY_HIDE_NAV = "hide_navigation"
        private const val KEY_AUTO_NAV = "auto_navigate_plan"
        private const val KEY_ISERV_URL = "iserv_base_url"
        private const val KEY_ALARM_ENABLED = "alarm_enabled"
        private const val KEY_ALARM_LEAD_MINUTES = "alarm_lead_minutes"
        private const val KEY_ALARM_EVENING_ENABLED = "alarm_evening_enabled"
        private const val KEY_ALARM_EVENING_HOUR = "alarm_evening_hour"
        private const val KEY_ALARM_EVENING_MINUTE = "alarm_evening_minute"
        private const val KEY_BREAK_NOTIFICATIONS = "break_notifications_enabled"
        private const val KEY_LAST_BG_SYNC_MILLIS = "last_bg_sync_millis"
        private const val KEY_LAST_BG_SYNC_STATUS = "last_bg_sync_status"
        private const val KEY_CACHED_LESSONS = "cached_weekly_lessons"
        private const val KEY_CACHED_PLAN_DATE = "cached_plan_date"

        const val DEFAULT_ISERV_URL = "https://amgsnet.de"
        const val DEFAULT_ALARM_LEAD_MINUTES = 90
        const val DEFAULT_EVENING_HOUR = 22
        const val DEFAULT_EVENING_MINUTE = 0
    }
}
