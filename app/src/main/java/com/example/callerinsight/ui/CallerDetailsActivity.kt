package com.example.callerinsight.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.example.callerinsight.R
import com.example.callerinsight.data.AppPreferences
import com.example.callerinsight.data.BlocklistRepository
import com.example.callerinsight.data.LookupHistoryRepository
import com.example.callerinsight.data.SharedPrefsKeyValueStore
import com.example.callerinsight.data.defaultCallerRepository
import com.example.callerinsight.databinding.ActivityCallerDetailsBinding
import com.example.callerinsight.domain.IdentificationSource
import com.example.callerinsight.util.CallScreeningRole
import com.example.callerinsight.util.PakistanPhoneNumber

/**
 * Shows what this phone knows about one number, where that information came from, and its
 * blocking status. The name comes only from notes saved on this phone.
 */
class CallerDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCallerDetailsBinding
    private lateinit var e164: String

    private val store by lazy { SharedPrefsKeyValueStore(this) }
    private val blocklist by lazy { BlocklistRepository(store) }
    private val history by lazy { LookupHistoryRepository(store) }
    private val prefs by lazy { AppPreferences(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check the number before showing anything. A missing or invalid number closes the screen.
        val parsed = PakistanPhoneNumber.parse(intent.getStringExtra(EXTRA_E164).orEmpty())
        if (parsed !is PakistanPhoneNumber.ParseResult.Valid) {
            toast(R.string.details_invalid)
            finish()
            return
        }
        e164 = parsed.e164

        enableEdgeToEdge()
        binding = ActivityCallerDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            insets
        }

        binding.callButton.setOnClickListener { openDialer() }
        binding.copyButton.setOnClickListener { copyNumber() }
        binding.blockToggleButton.setOnClickListener { toggleBlock() }
    }

    override fun onResume() {
        super.onResume()
        // finish() in onCreate does not stop onResume from running, so skip rendering when setup never completed.
        if (!::binding.isInitialized) return
        render()
    }

    private fun render() {
        val info = defaultCallerRepository(store).lookup(e164)
        binding.detailsNumber.text = PakistanPhoneNumber.formatForDisplay(e164)
        binding.detailsName.text = info.displayName ?: getString(R.string.details_no_name)
        binding.detailsSourceChip.setText(sourceLabelRes(info.source))
        binding.detailsSourceText.setText(sourceDescriptionRes(info.source))

        // Blocking takes effect only when the user has turned it on and the screening role is held.
        // The text says so, rather than implying a block that will not happen.
        val blocked = blocklist.isBlocked(e164)
        val screeningActive = CallScreeningRole.status(this) == CallScreeningRole.Status.ACTIVE
        binding.blockStatusText.setText(
            when {
                !blocked -> R.string.details_block_off
                prefs.blockingEnabled && screeningActive -> R.string.details_block_on
                else -> R.string.details_block_saved_only
            },
        )
        binding.blockToggleButton.setText(if (blocked) R.string.details_unblock else R.string.details_block)

        val last = history.recent().firstOrNull { it.e164 == e164 }
        binding.lastSearchedText.isVisible = last != null
        if (last != null) {
            binding.lastSearchedText.text = getString(
                R.string.details_last_searched,
                DateUtils.getRelativeTimeSpanString(
                    last.searchedAtMillis,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                ),
            )
        }
    }

    private fun toggleBlock() {
        if (blocklist.isBlocked(e164)) {
            blocklist.remove(e164)
            toast(R.string.details_unblocked)
        } else {
            when (blocklist.add(e164)) {
                is BlocklistRepository.AddResult.Added,
                BlocklistRepository.AddResult.AlreadyBlocked -> toast(R.string.details_blocked)

                BlocklistRepository.AddResult.LimitReached -> toast(R.string.blocklist_limit)

                BlocklistRepository.AddResult.InvalidNumber -> toast(R.string.details_invalid)
            }
        }
        render()
    }

    private fun openDialer() {
        // ACTION_DIAL only opens the dialer with the number filled in. It does not place the call.
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", e164, null)))
        } catch (e: ActivityNotFoundException) {
            toast(R.string.details_no_dialer)
        }
    }

    private fun copyNumber() {
        getSystemService(ClipboardManager::class.java)?.setPrimaryClip(
            ClipData.newPlainText(getString(R.string.details_copy), e164),
        )
        toast(R.string.details_copied)
    }

    @StringRes
    private fun sourceLabelRes(source: IdentificationSource): Int = when (source) {
        IdentificationSource.VERIFIED -> R.string.source_verified_label
        IdentificationSource.LOCALLY_KNOWN -> R.string.source_local_label
        IdentificationSource.REMOTELY_IDENTIFIED -> R.string.source_remote_label
        IdentificationSource.UNVERIFIED -> R.string.source_unverified_label
        IdentificationSource.UNKNOWN -> R.string.source_unknown_label
        IdentificationSource.RESTRICTED -> R.string.source_restricted_label
    }

    @StringRes
    private fun sourceDescriptionRes(source: IdentificationSource): Int = when (source) {
        IdentificationSource.VERIFIED -> R.string.source_verified_text
        IdentificationSource.LOCALLY_KNOWN -> R.string.source_local_text
        IdentificationSource.REMOTELY_IDENTIFIED -> R.string.source_remote_text
        IdentificationSource.UNVERIFIED -> R.string.source_unverified_text
        IdentificationSource.UNKNOWN -> R.string.source_unknown_text
        IdentificationSource.RESTRICTED -> R.string.source_restricted_text
    }

    private fun toast(@StringRes message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_E164 = "com.example.callerinsight.extra.E164"

        fun intent(context: Context, e164: String): Intent =
            Intent(context, CallerDetailsActivity::class.java).putExtra(EXTRA_E164, e164)
    }
}
