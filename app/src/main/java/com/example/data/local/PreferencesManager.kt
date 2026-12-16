package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppPreferences
import com.example.data.model.AuthMode
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tallyDataStore: DataStore<Preferences> by preferencesDataStore(name = "tally_prefs")

object SecurityPinHelper {
    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean {
        if (salt.isBlank() || expectedHash.isBlank()) return false
        return hashPin(pin, salt) == expectedHash
    }
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val AUTH_MODE = stringPreferencesKey("auth_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")
        val DAILY_SPEND_LIMIT = doublePreferencesKey("daily_spend_limit")
        val HIDE_BALANCES = booleanPreferencesKey("hide_balances")
        val VIRTUAL_CARD_ACTIVE = booleanPreferencesKey("virtual_card_active")
        val BILL_REMINDERS_ENABLED = booleanPreferencesKey("bill_reminders_enabled")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PARTNER_CODE = stringPreferencesKey("partner_code")
        val LINKED_PARTNER_CODE = stringPreferencesKey("linked_partner_code")
    }

    val preferencesFlow: Flow<AppPreferences> = context.tallyDataStore.data.map { prefs ->
        val authModeRaw = prefs[Keys.AUTH_MODE] ?: AuthMode.UNDECIDED.name
        val partnerCode = prefs[Keys.PARTNER_CODE].orEmpty().ifBlank { generatePartnerCode() }
        AppPreferences(
            authMode = enumValues<AuthMode>().firstOrNull { it.name == authModeRaw } ?: AuthMode.UNDECIDED,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: true,
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Personal Ledger",
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "USD",
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 2500.0,
            dailySpendLimit = prefs[Keys.DAILY_SPEND_LIMIT] ?: 100.0,
            hideBalances = prefs[Keys.HIDE_BALANCES] ?: false,
            virtualCardActive = prefs[Keys.VIRTUAL_CARD_ACTIVE] ?: true,
            billRemindersEnabled = prefs[Keys.BILL_REMINDERS_ENABLED] ?: true,
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH].orEmpty(),
            pinSalt = prefs[Keys.PIN_SALT].orEmpty(),
            partnerCode = partnerCode,
            linkedPartnerCode = prefs[Keys.LINKED_PARTNER_CODE].orEmpty()
        )
    }

    suspend fun ensurePartnerCode(): String {
        var code = ""
        context.tallyDataStore.edit { prefs ->
            val existing = prefs[Keys.PARTNER_CODE].orEmpty()
            code = existing.ifBlank {
                generatePartnerCode().also { prefs[Keys.PARTNER_CODE] = it }
            }
        }
        return code
    }

    suspend fun setAuthMode(mode: AuthMode) {
        context.tallyDataStore.edit { it[Keys.AUTH_MODE] = mode.name }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.tallyDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun updateProfile(displayName: String, currencyCode: String) {
        context.tallyDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName.trim().take(60).ifBlank { "Personal Ledger" }
            prefs[Keys.CURRENCY_CODE] = currencyCode.uppercase()
        }
    }

    suspend fun updateBudgets(monthlyBudget: Double, dailySpendLimit: Double) {
        context.tallyDataStore.edit { prefs ->
            prefs[Keys.MONTHLY_BUDGET] = monthlyBudget.coerceAtLeast(0.0)
            prefs[Keys.DAILY_SPEND_LIMIT] = dailySpendLimit.coerceAtLeast(0.0)
        }
    }

    suspend fun setHideBalances(hidden: Boolean) {
        context.tallyDataStore.edit { it[Keys.HIDE_BALANCES] = hidden }
    }

    suspend fun setVirtualCardActive(active: Boolean) {
        context.tallyDataStore.edit { it[Keys.VIRTUAL_CARD_ACTIVE] = active }
    }

    suspend fun setBillRemindersEnabled(enabled: Boolean) {
        context.tallyDataStore.edit { it[Keys.BILL_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setPin(pin: String) {
        val salt = SecurityPinHelper.generateSalt()
        val hash = SecurityPinHelper.hashPin(pin, salt)
        context.tallyDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_ENABLED] = true
        }
    }

    suspend fun clearPin() {
        context.tallyDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = false
            prefs[Keys.PIN_HASH] = ""
            prefs[Keys.PIN_SALT] = ""
        }
    }

    suspend fun setLinkedPartnerCode(code: String) {
        context.tallyDataStore.edit { it[Keys.LINKED_PARTNER_CODE] = code.trim().uppercase() }
    }

    suspend fun resetAllPreferences() {
        context.tallyDataStore.edit { prefs ->
            val currentAuthMode = prefs[Keys.AUTH_MODE]
            prefs.clear()
            if (currentAuthMode != null) {
                prefs[Keys.AUTH_MODE] = currentAuthMode
            }
            prefs[Keys.PARTNER_CODE] = generatePartnerCode()
        }
    }

    private fun generatePartnerCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return (1..6).map { chars[random.nextInt(chars.length)] }.joinToString("")
    }
}
