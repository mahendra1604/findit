package com.example.android_project2.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.android_project2.data.model.AiMatchResult
import com.example.android_project2.data.model.CampusItem
import com.example.android_project2.databinding.ItemAiMatchCardBinding

class AiMatchAdapter(
    private val onConnectClick: (CampusItem) -> Unit
) : RecyclerView.Adapter<AiMatchAdapter.AiMatchViewHolder>() {

    private val matches = mutableListOf<AiMatchResult>()

    fun submitList(newMatches: List<AiMatchResult>) {
        matches.clear()
        matches.addAll(newMatches)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AiMatchViewHolder {
        val binding = ItemAiMatchCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AiMatchViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AiMatchViewHolder, position: Int) {
        holder.bind(matches[position])
    }

    override fun getItemCount(): Int = matches.size

    inner class AiMatchViewHolder(
        private val binding: ItemAiMatchCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(result: AiMatchResult) {
            val lost = result.lostItem
            val found = result.foundItem

            binding.tvMatchScore.text = "${result.matchPercentage}% Match"

            // Lost info
            binding.tvLostTitle.text = lost.title
            binding.tvLostLoc.text = "📍 ${lost.campusLocation}"

            // Found info
            binding.tvFoundTitle.text = found.title
            binding.tvFoundLoc.text = "📍 ${found.campusLocation}"

            // Matching Reasoning
            val reasonsText = StringBuilder("Match Details:\n")
            result.matchingReasons.forEach { reason ->
                reasonsText.append("• ").append(reason).append("\n")
            }
            binding.tvMatchReasons.text = reasonsText.toString().trim()

            // Button action
            binding.btnViewMatchDetails.setOnClickListener {
                onConnectClick(found)
            }
        }
    }
}
