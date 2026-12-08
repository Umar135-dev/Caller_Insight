package com.example.callerinsight.ui

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.callerinsight.R
import com.example.callerinsight.data.BlockedNumber
import com.example.callerinsight.data.BlocklistRepository
import com.example.callerinsight.data.SharedPrefsKeyValueStore
import com.example.callerinsight.databinding.ActivityBlocklistBinding
import com.example.callerinsight.databinding.DialogAddBlockedNumberBinding
import com.example.callerinsight.domain.BlocklistFilter
import com.example.callerinsight.util.PakistanPhoneNumber
import com.example.callerinsight.util.phoneErrorRes
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

/**
 * Lists the numbers the user has saved. Saving a number here does not block calls by itself:
 * blocking applies only after the user turns it on in Settings.
 */
class BlocklistActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBlocklistBinding

    private val repository by lazy { BlocklistRepository(SharedPrefsKeyValueStore(this)) }

    private val adapter = BlocklistAdapter(
        onOpen = { openDetails(it) },
        onRemove = { confirmRemove(it) },
    )

    private var allEntries: List<BlockedNumber> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityBlocklistBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Keep content clear of the status bar and navigation bar. The list pads itself so the
        // last row can scroll above the add button.
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            insets
        }

        binding.blockedList.layoutManager = LinearLayoutManager(this)
        binding.blockedList.adapter = adapter
        binding.searchInput.doAfterTextChanged { applyFilter() }
        binding.clearAllButton.setOnClickListener { confirmClearAll() }
        binding.addNumberFab.setOnClickListener { showAddDialog() }
    }

    override fun onResume() {
        super.onResume()
        // Entries can change from Home or Settings while this screen is paused.
        allEntries = repository.entries()
        applyFilter()
    }

    private fun applyFilter() {
        val query = binding.searchInput.text?.toString().orEmpty()
        val visible = BlocklistFilter.filter(allEntries, query)
        adapter.submitList(visible)
        renderState(visibleCount = visible.size)
    }

    private fun renderState(visibleCount: Int) {
        val total = allEntries.size
        binding.blocklistCount.text = resources.getQuantityString(R.plurals.blocklist_count, total, total)
        binding.clearAllButton.isVisible = total > 0

        val empty = visibleCount == 0
        binding.blockedList.isVisible = !empty
        binding.emptyState.isVisible = empty
        if (total == 0) {
            binding.emptyTitle.setText(R.string.blocklist_empty_title)
            binding.emptyText.setText(R.string.blocklist_empty_text)
        } else {
            binding.emptyTitle.setText(R.string.blocklist_no_match_title)
            binding.emptyText.setText(R.string.blocklist_no_match_text)
        }
    }

    private fun showAddDialog() {
        val content = DialogAddBlockedNumberBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.blocklist_add_title)
            .setView(content.root)
            .setPositiveButton(R.string.blocklist_add_confirm, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        // The positive button is handled here, not by the builder, so the dialog stays open
        // when the number is invalid and the user can correct it.
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (submitNumber(content)) dialog.dismiss()
            }
        }
        dialog.show()
    }

    /** Returns true when the number was saved and the dialog can close. */
    private fun submitNumber(content: DialogAddBlockedNumberBinding): Boolean {
        val raw = content.numberInput.text?.toString().orEmpty()
        val label = content.labelInput.text?.toString().orEmpty()
        content.numberLayout.error = null

        // Validate first, so the message names the actual problem. AddResult does not carry a reason.
        val parsed = PakistanPhoneNumber.parse(raw)
        if (parsed is PakistanPhoneNumber.ParseResult.Invalid) {
            content.numberLayout.error = getString(phoneErrorRes(parsed.reason))
            return false
        }

        return when (repository.add(raw, label)) {
            is BlocklistRepository.AddResult.Added -> {
                allEntries = repository.entries()
                applyFilter()
                Snackbar.make(binding.root, R.string.blocklist_added, Snackbar.LENGTH_SHORT).show()
                true
            }

            BlocklistRepository.AddResult.AlreadyBlocked -> {
                content.numberLayout.error = getString(R.string.blocklist_already)
                false
            }

            BlocklistRepository.AddResult.InvalidNumber -> {
                content.numberLayout.error = getString(R.string.error_invalid_format)
                false
            }

            BlocklistRepository.AddResult.LimitReached -> {
                content.numberLayout.error = getString(R.string.blocklist_limit)
                false
            }
        }
    }

    private fun confirmRemove(entry: BlockedNumber) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.blocklist_remove_title)
            .setMessage(getString(R.string.blocklist_remove_text, PakistanPhoneNumber.formatForDisplay(entry.e164)))
            .setPositiveButton(R.string.blocklist_remove) { _, _ ->
                repository.remove(entry.e164)
                allEntries = repository.entries()
                applyFilter()
                Snackbar.make(binding.root, R.string.blocklist_removed, Snackbar.LENGTH_SHORT).show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmClearAll() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.blocklist_clear_title)
            .setMessage(R.string.blocklist_clear_text)
            .setPositiveButton(R.string.blocklist_clear_confirm) { _, _ ->
                repository.clear()
                allEntries = repository.entries()
                applyFilter()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun openDetails(entry: BlockedNumber) {
        startActivity(CallerDetailsActivity.intent(this, entry.e164))
    }
}
