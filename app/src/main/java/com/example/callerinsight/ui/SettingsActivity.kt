package com.example.callerinsight.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.example.callerinsight.R
import com.example.callerinsight.data.AppPreferences
import com.example.callerinsight.data.BlocklistRepository
import com.example.callerinsight.data.LookupHistoryRepository
import com.example.callerinsight.data.SharedPrefsKeyValueStore
import com.example.callerinsight.data.ThemeMode
import com.example.callerinsight.databinding.ActivitySettingsBinding
import com.example.callerinsight.util.CallScreeningRole
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    private val prefs by lazy { AppPreferences(this) }
    private val store by lazy { SharedPrefsKeyValueStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            insets
        }

        binding.versionText.text = readVersion()

        // Select the saved option before the listener is attached, so selecting it does not fire a change.
        binding.themeGroup.check(themeButtonId(prefs.themeMode))
        binding.themeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val mode = themeModeFor(checkedId)
            if (mode != prefs.themeMode) {
                prefs.themeMode = mode
                // Applying the mode recreates visible activities, so the new colours take effect at once.
                AppCompatDelegate.setDefaultNightMode(mode.nightMode)
            }
        }

        // Writing only when the value differs keeps the listener harmless when renderScreening sets it.
        binding.blockingSwitch.setOnCheckedChangeListener { _, checked ->
            if (checked != prefs.blockingEnabled) prefs.blockingEnabled = checked
        }
        binding.manageRoleButton.setOnClickListener { openScreeningSettings() }
        binding.settingsClearHistory.setOnClickListener { confirmClearHistory() }
        binding.settingsClearBlocklist.setOnClickListener { confirmClearBlocklist() }
    }

    override fun onResume() {
        super.onResume()
        // The role can change in system settings while this screen is paused.
        renderScreening()
    }

    private fun renderScreening() {
        val status = CallScreeningRole.status(this)
        val active = status == CallScreeningRole.Status.ACTIVE

        // Blocking needs the screening role. Without it, the switch is shown but cannot be changed.
        binding.blockingSwitch.isEnabled = active
        binding.blockingSwitch.isChecked = prefs.blockingEnabled
        binding.blockingStatus.setText(
            if (active) R.string.settings_blocking_on else R.string.settings_blocking_needs_role,
        )

        binding.screeningStatus.setText(
            when (status) {
                CallScreeningRole.Status.ACTIVE -> R.string.settings_screening_status_active
                CallScreeningRole.Status.INACTIVE -> R.string.settings_screening_status_inactive
                CallScreeningRole.Status.UNSUPPORTED -> R.string.settings_screening_unsupported
            },
        )
        binding.manageRoleButton.isVisible = status != CallScreeningRole.Status.UNSUPPORTED
    }

    private fun confirmClearHistory() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_clear_history_title)
            .setMessage(R.string.settings_clear_history_text)
            .setPositiveButton(R.string.settings_clear_confirm) { _, _ ->
                LookupHistoryRepository(store).clear()
                toast(R.string.settings_cleared)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmClearBlocklist() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_clear_blocklist_title)
            .setMessage(R.string.settings_clear_blocklist_text)
            .setPositiveButton(R.string.settings_clear_confirm) { _, _ ->
                BlocklistRepository(store).clear()
                toast(R.string.settings_cleared)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun openScreeningSettings() {
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        } catch (e: ActivityNotFoundException) {
            toast(R.string.protection_unavailable)
        }
    }

    @Suppress("DEPRECATION")
    private fun readVersion(): String {
        // getPackageInfo(name, flags) is deprecated from Android 13, so the newer overload is used there.
        val info = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                packageManager.getPackageInfo(packageName, 0)
            }
        } catch (e: PackageManager.NameNotFoundException) {
            return getString(R.string.version_unknown)
        }
        return getString(
            R.string.version_format,
            info.versionName.orEmpty(),
            PackageInfoCompat.getLongVersionCode(info),
        )
    }

    @IdRes
    private fun themeButtonId(mode: ThemeMode): Int = when (mode) {
        ThemeMode.SYSTEM -> R.id.themeSystem
        ThemeMode.LIGHT -> R.id.themeLight
        ThemeMode.DARK -> R.id.themeDark
    }

    private fun themeModeFor(@IdRes checkedId: Int): ThemeMode = when (checkedId) {
        R.id.themeLight -> ThemeMode.LIGHT
        R.id.themeDark -> ThemeMode.DARK
        else -> ThemeMode.SYSTEM
    }

    private fun toast(@StringRes message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
