package com.example.android_project2.ui

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.example.android_project2.R
import com.example.android_project2.data.model.CampusItem
import com.example.android_project2.data.model.ItemStatus
import com.example.android_project2.data.model.ItemType
import com.example.android_project2.data.repository.CampusRepository
import com.example.android_project2.data.repository.UserManager
import com.example.android_project2.databinding.ActivityItemDetailBinding
import com.example.android_project2.databinding.DialogClaimItemBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ItemDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityItemDetailBinding
    private var currentItem: CampusItem? = null

    companion object {
        const val EXTRA_ITEM_ID = "extra_item_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)
        binding = ActivityItemDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, windowInsets ->
            val statusBars = windowInsets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
            binding.toolbarContainer.updatePadding(top = statusBars.top)
            val navBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            binding.root.updatePadding(bottom = navBars.bottom)
            windowInsets
        }
        ViewCompat.requestApplyInsets(binding.root)

        val itemId = intent.getStringExtra(EXTRA_ITEM_ID)
        currentItem = itemId?.let { CampusRepository.getItemById(it) }

        if (currentItem == null) {
            Toast.makeText(this, "Item details could not be found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupViews()
        setupListeners()
    }

    private fun setupViews() {
        val item = currentItem ?: return

        binding.tvDetailTitle.text = item.title
        binding.tvDetailDescription.text = item.description
        binding.tvDetailLocation.text = item.campusLocation
        binding.tvDetailDate.text = item.datePosted
        binding.tvDetailCategory.text = "${item.category.emoji} ${item.category.displayName}"
        binding.tvDetailReporterName.text = item.reporterName
        binding.tvDetailReporterContact.text = item.reporterContact

        // Photo Banner
        if (!item.imageUri.isNullOrBlank()) {
            val file = java.io.File(item.imageUri!!)
            if (file.exists()) {
                binding.cardDetailPhoto.visibility = View.VISIBLE
                binding.ivDetailPhoto.setImageURI(android.net.Uri.fromFile(file))
            } else {
                binding.cardDetailPhoto.visibility = View.GONE
            }
        } else {
            binding.cardDetailPhoto.visibility = View.GONE
        }

        // Status badge & Claim Management
        when (item.status) {
            ItemStatus.RESOLVED, ItemStatus.CLAIMED -> {
                binding.tvDetailStatus.text = "RESOLVED"
                binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_claimed)
                binding.tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_claimed))
                binding.btnClaimItem.visibility = View.GONE
                binding.btnResolveItem.visibility = View.GONE

                renderClaimStatusCard(item)
            }
            ItemStatus.VERIFIED -> {
                binding.tvDetailStatus.text = "VERIFIED • READY FOR PICKUP"
                binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_verified)
                binding.tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.status_verified))
                binding.btnClaimItem.visibility = View.GONE
                binding.btnResolveItem.visibility = View.GONE

                renderClaimStatusCard(item)
            }
            ItemStatus.CLAIM_PENDING -> {
                binding.tvDetailStatus.text = "CLAIM PENDING REVIEW"
                binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_pending)
                binding.tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.status_pending))
                binding.btnClaimItem.visibility = View.GONE
                binding.btnResolveItem.visibility = View.VISIBLE
                binding.btnResolveItem.text = "Cancel Claim / Mark Resolved"

                renderClaimStatusCard(item)
            }
            ItemStatus.OPEN -> {
                binding.cardClaimStatus.visibility = View.GONE
                binding.btnResolveItem.visibility = View.GONE

                if (item.type == ItemType.FOUND) {
                    binding.tvDetailStatus.text = "FOUND"
                    binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_found)
                    binding.tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_found))
                    binding.btnClaimItem.visibility = View.VISIBLE
                    binding.btnClaimItem.text = "Claim This Item (Verify Ownership)"
                } else {
                    binding.tvDetailStatus.text = "LOST"
                    binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_lost)
                    binding.tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_lost))
                    binding.btnClaimItem.visibility = View.VISIBLE
                    binding.btnClaimItem.text = "I Found & Return This Item"
                }
            }
        }

        // Safe Depository & Handoff Guidance
        if (!item.safeLocation.isNullOrBlank()) {
            binding.cardSafeCustody.visibility = View.VISIBLE
            binding.tvDetailSafeLocation.text = item.safeLocation

            if (item.safeLocation!!.contains("Kept with Finder", ignoreCase = true)) {
                binding.tvSafeCustodyHeader.text = "🤝 Direct Campus Handover"
                binding.tvSafeHandoffInstructions.text = "The finder is currently holding this item. For personal safety, arrange to meet in an open, crowded campus area during daylight hours (e.g. Central Cafeteria or Main Library Entrance)."
            } else {
                binding.tvSafeCustodyHeader.text = "🏛️ Official Campus Depository"
                binding.tvSafeHandoffInstructions.text = "📌 How to collect: Visit this campus desk in person, present your Student ID card, and show your verified claim in this app."
            }
        } else if (item.type == ItemType.FOUND) {
            binding.cardSafeCustody.visibility = View.VISIBLE
            binding.tvDetailSafeLocation.text = "Kept with Finder"
            binding.tvSafeCustodyHeader.text = "🤝 Direct Campus Handover"
            binding.tvSafeHandoffInstructions.text = "Arrange to meet in a busy, public area during daylight hours (e.g. Central Cafeteria or Central Library entrance)."
        } else {
            binding.cardSafeCustody.visibility = View.GONE
        }

        // Tags
        if (item.aiTags.isNotEmpty()) {
            binding.tvDetailAiTags.visibility = View.VISIBLE
            binding.tvDetailAiTags.text = item.aiTags.joinToString(" • ")
        } else {
            binding.tvDetailAiTags.visibility = View.GONE
        }

        // Verification Question
        binding.tvDetailVerificationQuestion.text = item.claimVerificationQuestion
            ?: "Describe a distinct identifying mark or serial detail to verify ownership."
    }

    private fun renderClaimStatusCard(item: CampusItem) {
        binding.cardClaimStatus.visibility = View.VISIBLE

        val timeStr = item.claimTimestamp?.let {
            SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(it))
        } ?: "Recently"
        binding.tvClaimTimestamp.text = timeStr

        val claimantInfo = buildString {
            if (!item.claimantName.isNullOrBlank()) append("👤 ${item.claimantName}")
            if (!item.claimantStudentId.isNullOrBlank()) append(" • ID: ${item.claimantStudentId}")
            if (!item.claimantContact.isNullOrBlank()) append(" • 📞 ${item.claimantContact}")
        }
        binding.tvClaimantDetails.text = if (claimantInfo.isNotEmpty()) claimantInfo else "Reported via FindIt Campus"
        binding.tvClaimAnswer.text = item.claimAnswer ?: "Ownership verified by reporter/finder."

        when (item.status) {
            ItemStatus.CLAIM_PENDING -> {
                binding.tvClaimStatusBadge.text = "🟡 CLAIM PENDING REVIEW"
                binding.tvClaimStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending)
                binding.tvClaimStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.status_pending))
                binding.tvClaimHeadline.text = "Claimant submitted proof of ownership:"
                binding.btnApproveClaim.visibility = View.VISIBLE
                binding.btnConfirmHandedOver.visibility = View.GONE
            }
            ItemStatus.VERIFIED -> {
                binding.tvClaimStatusBadge.text = "🟢 OWNERSHIP VERIFIED"
                binding.tvClaimStatusBadge.setBackgroundResource(R.drawable.bg_badge_verified)
                binding.tvClaimStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.status_verified))
                binding.tvClaimHeadline.text = "Proof approved! Ready for safe handoff / pickup:"
                binding.btnApproveClaim.visibility = View.GONE
                binding.btnConfirmHandedOver.visibility = View.VISIBLE
            }
            ItemStatus.RESOLVED, ItemStatus.CLAIMED -> {
                binding.tvClaimStatusBadge.text = "✅ ITEM RETURNED & RESOLVED"
                binding.tvClaimStatusBadge.setBackgroundResource(R.drawable.bg_badge_claimed)
                binding.tvClaimStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.accent_claimed))
                binding.tvClaimHeadline.text = "Successfully reunited with owner:"
                binding.btnApproveClaim.visibility = View.GONE
                binding.btnConfirmHandedOver.visibility = View.GONE
            }
            else -> {
                binding.cardClaimStatus.visibility = View.GONE
            }
        }
    }

    private fun setupListeners() {
        val item = currentItem ?: return

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })

        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnShare.setOnClickListener {
            val shareText = "Campus Lost & Found Alert: ${item.title} (${item.type.label}) at ${item.campusLocation}. Contact: ${item.reporterContact}"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(intent, "Share Campus Alert"))
        }

        binding.btnCallReporter.setOnClickListener {
            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${item.reporterContact}"))
            try {
                startActivity(dialIntent)
            } catch (e: Exception) {
                Toast.makeText(this, "Could not open dialer for ${item.reporterContact}", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnEmailReporter.setOnClickListener {
            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(item.reporterContact))
                putExtra(Intent.EXTRA_SUBJECT, "Regarding your ${item.type.label} Item: ${item.title}")
            }
            try {
                startActivity(emailIntent)
            } catch (e: Exception) {
                Toast.makeText(this, "Could not open mail client", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnClaimItem.setOnClickListener {
            showClaimVerificationDialog()
        }

        binding.btnApproveClaim.setOnClickListener {
            showApproveClaimDialog()
        }

        binding.btnConfirmHandedOver.setOnClickListener {
            showConfirmHandedOverDialog()
        }

        binding.btnResolveItem.setOnClickListener {
            CampusRepository.resolveItem(item.id)
            currentItem = CampusRepository.getItemById(item.id)
            setupViews()
            Toast.makeText(this, "Item marked as resolved/returned! Thank you.", Toast.LENGTH_LONG).show()
        }
    }

    private fun showApproveClaimDialog() {
        val item = currentItem ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle("Approve Ownership Claim?")
            .setMessage("Have you verified the claimant's answer:\n\n\"${item.claimAnswer}\"\n\nApproving authorizes ${item.claimantName} (${item.claimantStudentId}) to collect the item from the designated location.")
            .setPositiveButton("Approve Claim") { _, _ ->
                CampusRepository.verifyClaim(item.id)
                currentItem = CampusRepository.getItemById(item.id)
                setupViews()
                Toast.makeText(this, "Claim approved! Ready for pickup / collection.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showConfirmHandedOverDialog() {
        val item = currentItem ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle("Confirm Item Returned?")
            .setMessage("Confirm that this item has been safely collected and returned to ${item.claimantName} (${item.claimantStudentId})?")
            .setPositiveButton("Confirm Reunited 🎉") { _, _ ->
                CampusRepository.resolveItem(item.id)
                currentItem = CampusRepository.getItemById(item.id)
                setupViews()
                Toast.makeText(this, "Item marked as returned and resolved! 🎉", Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Not Yet", null)
            .show()
    }

    private fun showClaimVerificationDialog() {
        val item = currentItem ?: return

        val dialogBinding = DialogClaimItemBinding.inflate(LayoutInflater.from(this))
        dialogBinding.tvDialogChallengeQuestion.text = item.claimVerificationQuestion
            ?: "Describe a distinct identifying mark or serial detail."

        val user = UserManager.getCurrentUser(this)
        if (user != null) {
            dialogBinding.etDialogName.setText(user.name)
            if (user.studentId.isNotEmpty()) dialogBinding.etDialogStudentId.setText(user.studentId)
            if (user.phone.isNotEmpty()) dialogBinding.etDialogPhone.setText(user.phone)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Submit Ownership Claim")
            .setView(dialogBinding.root)
            .setPositiveButton("Submit Claim", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            val submitBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            submitBtn.setOnClickListener {
                val answer = dialogBinding.etDialogAnswer.text.toString().trim()
                val name = dialogBinding.etDialogName.text.toString().trim()
                val studentId = dialogBinding.etDialogStudentId.text.toString().trim()
                val phone = dialogBinding.etDialogPhone.text.toString().trim()

                if (answer.isEmpty()) {
                    dialogBinding.tilDialogAnswer.error = "Answer is required"
                    return@setOnClickListener
                } else {
                    dialogBinding.tilDialogAnswer.error = null
                }

                if (name.isEmpty()) {
                    dialogBinding.tilDialogName.error = "Name is required"
                    return@setOnClickListener
                } else {
                    dialogBinding.tilDialogName.error = null
                }

                if (studentId.isEmpty()) {
                    dialogBinding.tilDialogStudentId.error = "Student ID is required"
                    return@setOnClickListener
                } else {
                    dialogBinding.tilDialogStudentId.error = null
                }

                if (phone.isEmpty()) {
                    dialogBinding.tilDialogPhone.error = "Phone is required"
                    return@setOnClickListener
                } else {
                    dialogBinding.tilDialogPhone.error = null
                }

                // Save claim
                CampusRepository.submitClaim(item.id, name, phone, studentId, answer)
                currentItem = CampusRepository.getItemById(item.id)
                setupViews()
                dialog.dismiss()

                // Show Next Steps Confirmation Dialog
                val pickupPlace = if (!item.safeLocation.isNullOrBlank()) {
                    item.safeLocation
                } else {
                    "Campus Safe Meeting Spot (Central Cafeteria / Library Entrance)"
                }

                MaterialAlertDialogBuilder(this)
                    .setTitle("Claim Submitted Successfully! 🎉")
                    .setMessage(
                        "Your verification proof has been recorded:\n\"$answer\"\n\n" +
                                "📍 Next Step: Handoff Location:\n$pickupPlace\n\n" +
                                "📌 Please carry your Student ID Card ($studentId) when meeting or collecting your item from campus security or the front desk."
                    )
                    .setPositiveButton("Understood", null)
                    .show()
            }
        }

        dialog.show()
    }
}
