package com.example.callerinsight

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateUtils
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import com.example.callerinsight.data.BlocklistRepository
import com.example.callerinsight.data.LookupHistoryRepository
import com.example.callerinsight.data.SharedPrefsKeyValueStore
import com.example.callerinsight.data.defaultCallerRepository
import com.example.callerinsight.databinding.ActivityMainBinding
import com.example.callerinsight.databinding.ItemRecentLookupBinding
import com.example.callerinsight.ui.BlocklistActivity
import com.example.callerinsight.ui.CallerDetailsActivity
import com.example.callerinsight.ui.SettingsActivity
import com.example.callerinsight.util.CallScreeningRole
import com.example.callerinsight.util.PakistanPhoneNumber
import com.example.callerinsight.util.phoneErrorRes

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // Created on first use. SharedPrefsKeyValueStore holds the application context, not this activity.
    private val store by lazy { SharedPrefsKeyValueStore(this) }
    private val history by lazy { LookupHistoryRepository(store) }
    private val blocklist by lazy { BlocklistRepository(store) }
    private val callers by lazy { defaultCallerRepository(store) }

    // Set by the last valid search. "View details" opens this number, and it is cleared when the input changes.
    private var validatedE164: String? = null

    // The system role dialog does not reliably report the outcome, so the card re-reads
    // the real role state whenever the dialog returns.
    private val roleRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { renderProtection() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Pad for the system bars, and for the keyboard while it is open. With edge-to-edge
        // enforced, adjustResize no longer moves the content, so the keyboard inset is applied here.
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.updatePadding(
                left = bars.left,
                top = bars.top,
                right = bars.right,
                bottom = maxOf(bars.bottom, ime.bottom),
            )
            insets
        }

        binding.settingsButton.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.openBlocklistButton.setOnClickListener {
            startActivity(Intent(this, BlocklistActivity::class.java))
        }
        binding.enableProtectionButton.setOnClickListener { requestCallScreeningRole() }
        binding.manageProtectionButton.setOnClickListener { openDefaultAppsSettings() }
        binding.searchButton.setOnClickListener { runSearch() }
        binding.searchDetailsButton.setOnClickListener {
            validatedE164?.let { startActivity(CallerDetailsActivity.intent(this, it)) }
        }
        binding.clearHistoryButton.setOnClickListener {
            history.clear()
            renderRecent()
        }
        binding.phoneInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runSearch()
                true
            } else {
                false
            }
        }
        // Editing the number clears the previous result, so a stale answer is never shown.
        binding.phoneInput.doAfterTextChanged {
            validatedE164 = null
            binding.phoneInputLayout.error = null
            binding.searchFeedback.isVisible = false
            binding.searchDetailsButton.isVisible = false
        }

        renderRecent()
    }

    override fun onResume() {
        super.onResume()
        // The role can change in system settings, and the blocklist in Settings, while the app is in the background.
        renderProtection()
        renderBlocklistSummary()
        // Relative times ("5 minutes ago") are computed when rendered, so refresh them on return.
        renderRecent()
    }

    private fun renderProtection() {
        val status = CallScreeningRole.status(this)

        binding.enableProtectionButton.isVisible = status == CallScreeningRole.Status.INACTIVE
        binding.manageProtectionButton.isVisible = status == CallScreeningRole.Status.ACTIVE

        when (status) {
            CallScreeningRole.Status.ACTIVE -> showProtectionState(
                label = R.string.protection_status_active,
                background = R.color.ci_primary_container,
                foreground = R.color.ci_on_primary_container,
                description = R.string.protection_desc_active,
            )

            CallScreeningRole.Status.INACTIVE -> showProtectionState(
                label = R.string.protection_status_inactive,
                background = R.color.ci_warning_container,
                foreground = R.color.ci_on_warning_container,
                description = R.string.protection_desc_inactive,
            )

            CallScreeningRole.Status.UNSUPPORTED -> showProtectionState(
                label = R.string.protection_status_unsupported,
                background = R.color.ci_surface_high,
                foreground = R.color.ci_on_surface_variant,
                description = R.string.protection_desc_unsupported,
            )
        }
    }

    private fun showProtectionState(
        @StringRes label: Int,
        @ColorRes background: Int,
        @ColorRes foreground: Int,
        @StringRes description: Int,
    ) {
        binding.protectionStatus.setText(label)
        binding.protectionStatus.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(this, background),
        )
        binding.protectionStatus.setTextColor(ContextCompat.getColor(this, foreground))
        binding.protectionDescription.setText(description)
    }

    private fun renderBlocklistSummary() {
        val count = blocklist.entries().size
        binding.blocklistSummary.text = resources.getQuantityString(R.plurals.blocklist_count, count, count)
    }

    private fun requestCallScreeningRole() {
        val intent = CallScreeningRole.requestIntent(this)
        if (intent == null) {
            toast(R.string.protection_unavailable)
            return
        }
        try {
            roleRequestLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            toast(R.string.protection_unavailable)
        }
    }

    private fun openDefaultAppsSettings() {
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        } catch (e: ActivityNotFoundException) {
            toast(R.string.protection_unavailable)
        }
    }

    private fun runSearch() {
        val input = binding.phoneInput.text?.toString().orEmpty()
        when (val result = PakistanPhoneNumber.parse(input)) {
            is PakistanPhoneNumber.ParseResult.Valid -> {
                history.record(input)
                validatedE164 = result.e164
                binding.phoneInputLayout.error = null

                val name = callers.lookup(result.e164).displayName
                binding.searchFeedback.text = if (name != null) {
                    getString(R.string.lookup_known_as, name, result.formatted)
                } else {
                    getString(R.string.lookup_no_name, result.formatted)
                }
                binding.searchFeedback.isVisible = true
                binding.searchDetailsButton.isVisible = true
                hideKeyboard()
                renderRecent()
            }

            is PakistanPhoneNumber.ParseResult.Invalid -> {
                validatedE164 = null
                binding.searchFeedback.isVisible = false
                binding.searchDetailsButton.isVisible = false
                binding.phoneInputLayout.error = getString(phoneErrorRes(result.reason))
            }
        }
    }

    private fun renderRecent() {
        val records = history.recent()
        val hasRecords = records.isNotEmpty()
        binding.recentCard.isVisible = hasRecords
        binding.recentEmpty.isVisible = !hasRecords
        binding.clearHistoryButton.isVisible = hasRecords

        binding.recentList.removeAllViews()
        val now = System.currentTimeMillis()
        records.forEach { record ->
            val row = ItemRecentLookupBinding.inflate(layoutInflater, binding.recentList, false)
            row.recentNumber.text = PakistanPhoneNumber.formatForDisplay(record.e164)
            row.recentTime.text = DateUtils.getRelativeTimeSpanString(
                record.searchedAtMillis,
                now,
                DateUtils.MINUTE_IN_MILLIS,
            )
            // Tapping a recent number opens its details.
            row.root.setOnClickListener {
                startActivity(CallerDetailsActivity.intent(this, record.e164))
            }
            binding.recentList.addView(row.root)
        }
    }

    private fun hideKeyboard() {
        ViewCompat.getWindowInsetsController(binding.root)?.hide(WindowInsetsCompat.Type.ime())
    }

    private fun toast(@StringRes message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}