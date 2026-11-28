package com.example.android_project2.ui.adapter

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.android_project2.R
import com.example.android_project2.data.model.CampusNotification
import com.example.android_project2.data.model.ItemType
import com.example.android_project2.databinding.ItemNotificationBinding

class NotificationAdapter(
    private val onNotificationClick: (CampusNotification) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    private val notifications = mutableListOf<CampusNotification>()

    fun submitList(newNotifications: List<CampusNotification>) {
        notifications.clear()
        notifications.addAll(newNotifications)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val binding = ItemNotificationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return NotificationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        holder.bind(notifications[position])
    }

    override fun getItemCount(): Int = notifications.size

    inner class NotificationViewHolder(
        private val binding: ItemNotificationBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CampusNotification) {
            val context = itemView.context

            binding.tvNotifTitle.text = item.title
            binding.tvNotifMessage.text = item.message
            binding.tvNotifLocation.text = "📍 ${item.itemLocation}"

            val relativeTime = DateUtils.getRelativeTimeSpanString(
                item.timestamp,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
            )
            binding.tvNotifTime.text = relativeTime

            if (item.type == ItemType.FOUND) {
                binding.tvNotifTitle.setTextColor(ContextCompat.getColor(context, R.color.accent_found))
            } else {
                binding.tvNotifTitle.setTextColor(ContextCompat.getColor(context, R.color.accent_lost))
            }

            binding.viewUnreadDot.visibility = if (!item.isRead) View.VISIBLE else View.GONE

            itemView.setOnClickListener {
                onNotificationClick(item)
            }
        }
    }
}
