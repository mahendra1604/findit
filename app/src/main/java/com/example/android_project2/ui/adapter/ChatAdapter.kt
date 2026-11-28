package com.example.android_project2.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.android_project2.R
import com.example.android_project2.data.model.CampusItem
import com.example.android_project2.data.model.ChatMessage
import com.example.android_project2.data.model.SenderType
import com.example.android_project2.databinding.ItemChatMessageBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatAdapter(
    private val onItemClick: (CampusItem) -> Unit
) : RecyclerView.Adapter<ChatAdapter.ChatViewHolder>() {

    private val messages = mutableListOf<ChatMessage>()
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun submitList(newMessages: List<ChatMessage>) {
        messages.clear()
        messages.addAll(newMessages)
        notifyDataSetChanged()
    }

    fun addMessage(msg: ChatMessage) {
        messages.add(msg)
        notifyItemInserted(messages.size - 1)
    }

    fun showTyping(modelName: String = "Campus Assistant") {
        val typingMsg = ChatMessage(
            id = "typing_indicator",
            text = "Thinking...",
            sender = SenderType.CAMPUS_AI,
            isTyping = true,
            modelName = modelName
        )
        messages.add(typingMsg)
        notifyItemInserted(messages.size - 1)
    }

    fun removeTyping() {
        val index = messages.indexOfFirst { it.isTyping }
        if (index != -1) {
            messages.removeAt(index)
            notifyItemRemoved(index)
        }
    }

    fun clearMessages() {
        messages.clear()
        notifyDataSetChanged()
    }

    fun getRecentMessages(limit: Int = 8): List<ChatMessage> {
        return messages.filter { !it.isTyping }.takeLast(limit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val binding = ItemChatMessageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ChatViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        holder.bind(messages[position])
    }

    override fun getItemCount(): Int = messages.size

    inner class ChatViewHolder(
        private val binding: ItemChatMessageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(message: ChatMessage) {
            val context = itemView.context
            val formattedTime = timeFormat.format(Date(message.timestamp))

            if (message.sender == SenderType.USER) {
                binding.layoutUserMsg.visibility = View.VISIBLE
                binding.layoutAiMsg.visibility = View.GONE
                binding.tvUserMsgText.text = message.text
                binding.tvUserMsgTime.text = formattedTime
            } else {
                binding.layoutUserMsg.visibility = View.GONE
                binding.layoutAiMsg.visibility = View.VISIBLE

                if (message.isTyping) {
                    binding.tvAiMsgText.visibility = View.GONE
                    binding.layoutAiTyping.visibility = View.VISIBLE
                    binding.tvAiTypingText.text = "Searching campus records..."
                    binding.layoutAiFooter.visibility = View.GONE
                    binding.layoutChatItemsContainer.visibility = View.GONE
                } else {
                    binding.tvAiMsgText.visibility = View.VISIBLE
                    binding.layoutAiTyping.visibility = View.GONE
                    binding.tvAiMsgText.text = message.text

                    binding.layoutAiFooter.visibility = View.VISIBLE
                    binding.tvAiModelBadge.text = "Campus Assistant"
                    binding.tvAiMsgTime.text = formattedTime

                    // Render suggested campus items if present
                    binding.layoutChatItemsContainer.removeAllViews()
                    if (message.relatedItems.isNotEmpty()) {
                        binding.layoutChatItemsContainer.visibility = View.VISIBLE
                        for (item in message.relatedItems) {
                            val itemView = LayoutInflater.from(context).inflate(
                                android.R.layout.simple_list_item_2,
                                binding.layoutChatItemsContainer,
                                false
                            )
                            val text1 = itemView.findViewById<TextView>(android.R.id.text1)
                            val text2 = itemView.findViewById<TextView>(android.R.id.text2)

                            text1.text = "${item.category.emoji} ${item.title}"
                            text1.textSize = 13f
                            text1.setTextColor(context.getColor(R.color.primary_dark))

                            val locationText = if (!item.safeLocation.isNullOrBlank()) {
                                "📍 ${item.campusLocation} • 🛡️ At ${item.safeLocation}"
                            } else {
                                "📍 ${item.campusLocation} • [${item.type.label}]"
                            }
                            text2.text = locationText
                            text2.textSize = 11f

                            itemView.setBackgroundResource(R.drawable.bg_search_bar)
                            itemView.setPadding(16, 12, 16, 12)
                            val lp = ViewGroup.MarginLayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                            lp.bottomMargin = 8
                            itemView.layoutParams = lp

                            itemView.setOnClickListener {
                                onItemClick(item)
                            }
                            binding.layoutChatItemsContainer.addView(itemView)
                        }
                    } else {
                        binding.layoutChatItemsContainer.visibility = View.GONE
                    }
                }
            }
        }
    }
}
