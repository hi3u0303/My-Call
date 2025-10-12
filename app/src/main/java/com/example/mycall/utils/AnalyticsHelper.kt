package com.example.mycall.utils

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase

/**
 * AnalyticsHelper - Helper class để quản lý Firebase Analytics events
 * Tập trung tất cả analytics tracking vào một nơi để dễ quản lý và maintain
 */
object AnalyticsHelper {
    
    private lateinit var analytics: FirebaseAnalytics
    private lateinit var crashlytics: FirebaseCrashlytics
    
    /**
     * Khởi tạo Firebase Analytics và Crashlytics
     * Gọi method này trong Application onCreate()
     */
    fun init(context: Context) {
        analytics = Firebase.analytics
        crashlytics = Firebase.crashlytics
    }
    
    // ==================== User Journey Events ====================
    
    fun logOnboardingStarted() {
        analytics.logEvent("onboarding_started", null)
    }
    
    fun logOnboardingCompleted() {
        analytics.logEvent("onboarding_completed", null)
    }
    
    fun logOnboardingSkipped(page: Int) {
        analytics.logEvent("onboarding_skipped", Bundle().apply {
            putInt("page", page)
        })
    }
    
    fun logPrivacyPolicyAccepted() {
        analytics.logEvent("privacy_policy_accepted", null)
    }
    
    fun logPrivacyPolicyDeclined() {
        analytics.logEvent("privacy_policy_declined", null)
    }
    
    // ==================== Call Events ====================
    
    fun logCallMade(callType: String, simSlot: Int? = null) {
        analytics.logEvent("call_made", Bundle().apply {
            putString("call_type", callType) // "outgoing", "emergency"
            simSlot?.let { putInt("sim_slot", it) }
        })
    }
    
    fun logCallAnswered() {
        analytics.logEvent("call_answered", null)
    }
    
    fun logCallRejected() {
        analytics.logEvent("call_rejected", null)
    }
    
    fun logCallEnded(durationSeconds: Long) {
        analytics.logEvent("call_ended", Bundle().apply {
            putLong("duration_seconds", durationSeconds)
        })
    }
    
    // ==================== Fake Call Events ====================
    
    fun logFakeCallStarted(callType: String, countdownSeconds: Int) {
        analytics.logEvent("fake_call_started", Bundle().apply {
            putString("type", callType) // "incoming", "outgoing"
            putInt("countdown_seconds", countdownSeconds)
        })
    }
    
    fun logFakeCallAnswered() {
        analytics.logEvent("fake_call_answered", null)
    }
    
    fun logFakeCallEnded(durationSeconds: Long) {
        analytics.logEvent("fake_call_ended", Bundle().apply {
            putLong("duration_seconds", durationSeconds)
        })
    }
    
    fun logFakeCallCancelled() {
        analytics.logEvent("fake_call_cancelled", null)
    }
    
    // ==================== Contact Events ====================
    
    fun logContactAdded(source: String) {
        analytics.logEvent("contact_added", Bundle().apply {
            putString("source", source) // "manual", "sim", "import"
        })
    }
    
    fun logContactDeleted() {
        analytics.logEvent("contact_deleted", null)
    }
    
    fun logContactEdited() {
        analytics.logEvent("contact_edited", null)
    }
    
    fun logContactViewed() {
        analytics.logEvent("contact_viewed", null)
    }
    
    fun logContactPhotoAdded(source: String) {
        analytics.logEvent("contact_photo_added", Bundle().apply {
            putString("source", source) // "camera", "gallery"
        })
    }
    
    fun logContactNotesSaved() {
        analytics.logEvent("contact_notes_saved", null)
    }
    
    fun logContactAddedToFavorites() {
        analytics.logEvent("contact_added_to_favorites", null)
    }
    
    fun logContactRemovedFromFavorites() {
        analytics.logEvent("contact_removed_from_favorites", null)
    }
    
    // ==================== Blocking Events ====================
    
    fun logNumberBlocked(source: String) {
        analytics.logEvent("number_blocked", Bundle().apply {
            putString("source", source) // "manual", "contact", "call_log"
        })
    }
    
    fun logNumberUnblocked() {
        analytics.logEvent("number_unblocked", null)
    }
    
    fun logIncomingCallBlocked() {
        analytics.logEvent("incoming_call_blocked", null)
    }
    
    // ==================== Settings Events ====================
    
    fun logThemeChanged(theme: String) {
        analytics.logEvent("theme_changed", Bundle().apply {
            putString("theme", theme) // "light", "dark", "system"
        })
    }
    
    fun logWallpaperChanged(wallpaperType: String) {
        analytics.logEvent("wallpaper_changed", Bundle().apply {
            putString("type", wallpaperType) // "default", "gradient", "custom"
        })
    }
    
    fun logKeyboardSoundToggled(enabled: Boolean) {
        analytics.logEvent("keyboard_sound_toggled", Bundle().apply {
            putBoolean("enabled", enabled)
        })
    }
    
    fun logKeyboardVibrateToggled(enabled: Boolean) {
        analytics.logEvent("keyboard_vibrate_toggled", Bundle().apply {
            putBoolean("enabled", enabled)
        })
    }
    
    // ==================== Navigation Events ====================
    
    fun logScreenView(screenName: String, screenClass: String) {
        analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass)
        })
    }
    
    fun logTabSelected(tabName: String) {
        analytics.logEvent("tab_selected", Bundle().apply {
            putString("tab", tabName) // "contacts", "recents", "keypad", "favorites", "settings"
        })
    }
    
    // ==================== Search Events ====================
    
    fun logContactSearched(hasResults: Boolean, resultCount: Int = 0) {
        analytics.logEvent("contact_searched", Bundle().apply {
            putBoolean("has_results", hasResults)
            putInt("result_count", resultCount)
        })
    }
    
    // ==================== SIM Events ====================
    
    fun logSIMSelected(simCount: Int) {
        analytics.logEvent("sim_selected", Bundle().apply {
            putInt("available_sims", simCount)
        })
    }
    
    fun logSIMContactsImported(count: Int) {
        analytics.logEvent("sim_contacts_imported", Bundle().apply {
            putInt("contact_count", count)
        })
    }
    
    // ==================== Permission Events ====================
    
    fun logPermissionGranted(permission: String) {
        analytics.logEvent("permission_granted", Bundle().apply {
            putString("permission_type", permission)
        })
    }
    
    fun logPermissionDenied(permission: String) {
        analytics.logEvent("permission_denied", Bundle().apply {
            putString("permission_type", permission)
        })
    }
    
    // ==================== Error Events ====================
    
    fun logError(errorType: String, errorMessage: String? = null) {
        analytics.logEvent("app_error", Bundle().apply {
            putString("error_type", errorType)
            errorMessage?.let { putString("error_message", it) }
        })
    }
    
    // ==================== Feature Usage Events ====================
    
    fun logFeatureUsed(featureName: String) {
        analytics.logEvent("feature_used", Bundle().apply {
            putString("feature", featureName)
        })
    }
    
    // ==================== Crashlytics Methods ====================
    
    /**
     * Log non-fatal exception to Crashlytics
     * Sử dụng trong catch blocks để track errors không làm crash app
     */
    fun logException(exception: Throwable) {
        crashlytics.recordException(exception)
    }
    
    /**
     * Log custom message/breadcrumb to Crashlytics
     * Giúp hiểu context khi crash xảy ra
     */
    fun logCrashMessage(message: String) {
        crashlytics.log(message)
    }
    
    /**
     * Set user identifier cho Crashlytics
     * KHÔNG dùng thông tin cá nhân! Chỉ dùng anonymous ID
     */
    fun setCrashlyticsUserId(userId: String) {
        crashlytics.setUserId(userId)
    }
    
    /**
     * Set custom key-value để debug crashes
     * Example: setCustomKey("last_screen", "ContactDetail")
     */
    fun setCustomKey(key: String, value: String) {
        crashlytics.setCustomKey(key, value)
    }
    
    fun setCustomKey(key: String, value: Boolean) {
        crashlytics.setCustomKey(key, value)
    }
    
    fun setCustomKey(key: String, value: Int) {
        crashlytics.setCustomKey(key, value)
    }
    
    fun setCustomKey(key: String, value: Long) {
        crashlytics.setCustomKey(key, value)
    }
    
    /**
     * Enable/disable Crashlytics collection
     * Hữu ích cho user opt-out hoặc debug mode
     */
    fun setCrashlyticsCollectionEnabled(enabled: Boolean) {
        crashlytics.setCrashlyticsCollectionEnabled(enabled)
    }
    
    /**
     * Force a test crash (CHỈ dùng để test Crashlytics)
     * KHÔNG bao giờ call trong production code!
     */
    fun forceTestCrash() {
        throw RuntimeException("Test Crash from Firebase Crashlytics")
    }
}

