package io.github.turhe123.tipbillsplit

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.store by preferencesDataStore("tip_bill_split")

/** What is kept between launches. The bill amount is deliberately not saved. */
data class Saved(val quickTip: Int, val customTip: String, val roundUp: Boolean, val people: Int)

object SettingsStore {
    private val QUICK = intPreferencesKey("quick_tip")
    private val CUSTOM = stringPreferencesKey("custom_tip")
    private val ROUND = booleanPreferencesKey("round_up")
    private val PEOPLE = intPreferencesKey("people")

    suspend fun load(context: Context): Saved {
        val p = context.applicationContext.store.data.first()
        return Saved(
            quickTip = p[QUICK] ?: DEFAULT_TIP,
            customTip = (p[CUSTOM] ?: "").takeIf { BillMath.parseTip(it) != null } ?: "",
            roundUp = p[ROUND] ?: false,
            people = BillMath.clampPeople(p[PEOPLE] ?: 1),
        )
    }

    suspend fun save(context: Context, s: Saved) {
        context.applicationContext.store.edit {
            it[QUICK] = s.quickTip
            // An invalid custom value is not worth keeping.
            it[CUSTOM] = s.customTip.takeIf { t -> BillMath.parseTip(t) != null } ?: ""
            it[ROUND] = s.roundUp
            it[PEOPLE] = BillMath.clampPeople(s.people)
        }
    }

    const val DEFAULT_TIP = 15
}
