package com.example.callerinsight.ui

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.callerinsight.R
import com.example.callerinsight.data.BlockedNumber
import com.example.callerinsight.databinding.ItemBlockedNumberBinding
import com.example.callerinsight.util.PakistanPhoneNumber

/** Shows blocklist rows. DiffUtil animates only the rows that changed. */
class BlocklistAdapter(
    private val onOpen: (BlockedNumber) -> Unit,
    private val onRemove: (BlockedNumber) -> Unit,
) : ListAdapter<BlockedNumber, BlocklistAdapter.ViewHolder>(DIFF) {

    class ViewHolder(val binding: ItemBlockedNumberBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemBlockedNumberBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val context = holder.itemView.context
        with(holder.binding) {
            numberText.text = PakistanPhoneNumber.formatForDisplay(item.e164)
            labelText.text = item.label.ifBlank { context.getString(R.string.blocklist_no_label) }
            addedText.text = context.getString(
                R.string.blocklist_added_on,
                DateUtils.getRelativeTimeSpanString(
                    item.addedAtMillis,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                ),
            )
            root.setOnClickListener { onOpen(item) }
            removeButton.setOnClickListener { onRemove(item) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<BlockedNumber>() {
            override fun areItemsTheSame(oldItem: BlockedNumber, newItem: BlockedNumber): Boolean =
                oldItem.e164 == newItem.e164

            override fun areContentsTheSame(oldItem: BlockedNumber, newItem: BlockedNumber): Boolean =
                oldItem == newItem
        }
    }
}
