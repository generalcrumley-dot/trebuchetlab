package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.TrebuchetRatioProfile
import com.example.domain.model.TrebuchetSpec
import com.example.domain.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.trebuchetDataStore: DataStore<Preferences> by preferencesDataStore(name = "trebuchet_prefs")

data class SavedTrebuchetState(
    val unitSystem: UnitSystem,
    val spec: TrebuchetSpec
)

class TrebuchetPreferences(private val context: Context) {

    private object Keys {
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val PROFILE = stringPreferencesKey("profile")
        val SYNC_PROPORTIONS = booleanPreferencesKey("sync_proportions")
        val SHORT_ARM_M = doublePreferencesKey("short_arm_m")
        val LONG_ARM_M = doublePreferencesKey("long_arm_m")
        val PIVOT_HEIGHT_M = doublePreferencesKey("pivot_height_m")
        val SLING_LENGTH_M = doublePreferencesKey("sling_length_m")
        val CW_HANGER_M = doublePreferencesKey("cw_hanger_m")
        val BASE_LENGTH_M = doublePreferencesKey("base_length_m")
        val BASE_WIDTH_M = doublePreferencesKey("base_width_m")
        val CW_MASS_KG = doublePreferencesKey("cw_mass_kg")
        val PROJECTILE_MASS_KG = doublePreferencesKey("projectile_mass_kg")
        val RELEASE_PIN_DEG = doublePreferencesKey("release_pin_deg")
    }

    val savedState: Flow<SavedTrebuchetState?> = context.trebuchetDataStore.data.map { prefs ->
        val shortArm = prefs[Keys.SHORT_ARM_M] ?: return@map null
        val unitName = prefs[Keys.UNIT_SYSTEM] ?: UnitSystem.IMPERIAL.name
        val profileName = prefs[Keys.PROFILE] ?: TrebuchetRatioProfile.CLASSIC_4_TO_1.name
        val units = runCatching { UnitSystem.valueOf(unitName) }.getOrDefault(UnitSystem.IMPERIAL)
        val profile = runCatching { TrebuchetRatioProfile.valueOf(profileName) }.getOrDefault(TrebuchetRatioProfile.CLASSIC_4_TO_1)
        val spec = TrebuchetSpec(
            shortArmM = shortArm,
            longArmM = prefs[Keys.LONG_ARM_M] ?: (shortArm * profile.longToShort),
            pivotHeightM = prefs[Keys.PIVOT_HEIGHT_M] ?: (shortArm * profile.pivotHeightRatio),
            slingLengthM = prefs[Keys.SLING_LENGTH_M] ?: (shortArm * profile.longToShort * profile.slingToLongRatio),
            cwHangerM = prefs[Keys.CW_HANGER_M] ?: (shortArm * profile.hangerToShortRatio),
            baseLengthM = prefs[Keys.BASE_LENGTH_M] ?: (shortArm * profile.baseLengthToShortRatio),
            baseWidthM = prefs[Keys.BASE_WIDTH_M] ?: (shortArm * profile.baseWidthToShortRatio),
            cwMassKg = prefs[Keys.CW_MASS_KG] ?: 4.0,
            projectileMassKg = prefs[Keys.PROJECTILE_MASS_KG] ?: 0.04,
            releasePinAngleDeg = prefs[Keys.RELEASE_PIN_DEG] ?: 36.0,
            profile = profile,
            syncProportions = prefs[Keys.SYNC_PROPORTIONS] ?: true
        )
        SavedTrebuchetState(unitSystem = units, spec = spec)
    }

    suspend fun save(unitSystem: UnitSystem, spec: TrebuchetSpec) {
        context.trebuchetDataStore.edit { prefs ->
            prefs[Keys.UNIT_SYSTEM] = unitSystem.name
            prefs[Keys.PROFILE] = spec.profile.name
            prefs[Keys.SYNC_PROPORTIONS] = spec.syncProportions
            prefs[Keys.SHORT_ARM_M] = spec.shortArmM
            prefs[Keys.LONG_ARM_M] = spec.longArmM
            prefs[Keys.PIVOT_HEIGHT_M] = spec.pivotHeightM
            prefs[Keys.SLING_LENGTH_M] = spec.slingLengthM
            prefs[Keys.CW_HANGER_M] = spec.cwHangerM
            prefs[Keys.BASE_LENGTH_M] = spec.baseLengthM
            prefs[Keys.BASE_WIDTH_M] = spec.baseWidthM
            prefs[Keys.CW_MASS_KG] = spec.cwMassKg
            prefs[Keys.PROJECTILE_MASS_KG] = spec.projectileMassKg
            prefs[Keys.RELEASE_PIN_DEG] = spec.releasePinAngleDeg
        }
    }
}
