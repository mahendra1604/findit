package com.example.android_project2.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.android_project2.R
import com.example.android_project2.data.model.CampusItem
import com.example.android_project2.data.model.ItemStatus
import com.example.android_project2.data.model.ItemType
import com.example.android_project2.databinding.ItemCampusCardBinding

class CampusFeedAdapter(
    private val onItemClick: (CampusItem) -> Unit
) : RecyclerView.Adapter<CampusFeedAdapter.CampusViewHolder>() {

    private val items = mutableListOf<CampusItem>()

    fun submitList(newItems: List<CampusItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CampusViewHolder {
        val binding = ItemCampusCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CampusViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CampusViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class CampusViewHolder(
        private val binding: ItemCampusCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CampusItem) {
            val context = itemView.context

            // Title & Description
            binding.tvItemTitle.text = item.title
            binding.tvItemDescription.text = item.description
            binding.tvCampusLocation.text = item.campusLocation
            binding.tvItemDate.text = item.datePosted
            binding.tvItemCategoryBadge.text = "${item.category.emoji} ${item.category.displayName}"

            // Photo Banner (if present)
            if (!item.imageUri.isNullOrBlank()) {
                val file = java.io.File(item.imageUri!!)
                if (file.exists()) {
                    binding.cardItemImage.visibility = View.VISIBLE
                    binding.ivItemCardPhoto.setImageURI(android.net.Uri.fromFile(file))
                } else {
                    binding.cardItemImage.visibility = View.GONE
                }
            } else {
                binding.cardItemImage.visibility = View.GONE
            }

            // Status & Type Badge
            when {
                item.status == ItemStatus.RESOLVED || item.status == ItemStatus.CLAIMED -> {
                    binding.tvItemTypeBadge.text = "RESOLVED"
                    binding.tvItemTypeBadge.setBackgroundResource(R.drawable.bg_badge_claimed)
                    binding.tvItemTypeBadge.setTextColor(ContextCompat.getColor(context, R.color.accent_claimed))
                }
                item.status == ItemStatus.VERIFIED -> {
                    binding.tvItemTypeBadge.text = "VERIFIED • READY"
                    binding.tvItemTypeBadge.setBackgroundResource(R.drawable.bg_badge_verified)
                    binding.tvItemTypeBadge.setTextColor(ContextCompat.getColor(context, R.color.status_verified))
                }
                item.status == ItemStatus.CLAIM_PENDING -> {
                    binding.tvItemTypeBadge.text = "CLAIM PENDING"
                    binding.tvItemTypeBadge.setBackgroundResource(R.drawable.bg_badge_pending)
                    binding.tvItemTypeBadge.setTextColor(ContextCompat.getColor(context, R.color.status_pending))
                }
                item.type == ItemType.FOUND -> {
                    binding.tvItemTypeBadge.text = "FOUND"
                    binding.tvItemTypeBadge.setBackgroundResource(R.drawable.bg_badge_found)
                    binding.tvItemTypeBadge.setTextColor(ContextCompat.getColor(context, R.color.accent_found))
                }
                else -> {
                    binding.tvItemTypeBadge.text = "LOST"
                    binding.tvItemTypeBadge.setBackgroundResource(R.drawable.bg_badge_lost)
                    binding.tvItemTypeBadge.setTextColor(ContextCompat.getColor(context, R.color.accent_lost))
                }
            }

            // Tags
            if (item.aiTags.isNotEmpty()) {
                binding.tvAiTags.visibility = View.VISIBLE
                binding.tvAiTags.text = item.aiTags.take(3).joinToString(" • ")
            } else {
                binding.tvAiTags.visibility = View.GONE
            }

            // Safe Location (for found items)
            if (item.type == ItemType.FOUND && !item.safeLocation.isNullOrBlank()) {
                binding.layoutSafeLocation.visibility = View.VISIBLE
                binding.tvSafeLocationText.text = "Safe with: ${item.safeLocation}"
            } else {
                binding.layoutSafeLocation.visibility = View.GONE
            }

            // Click listener
            itemView.setOnClickListener {
                onItemClick(item)
            }
        }
    }
}
