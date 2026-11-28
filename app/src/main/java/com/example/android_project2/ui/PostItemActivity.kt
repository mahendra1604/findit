package com.example.android_project2.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import com.example.android_project2.ai.CampusAiEngine
import com.example.android_project2.data.model.CampusItem
import com.example.android_project2.data.model.CampusLocations
import com.example.android_project2.data.model.CampusSafeSpots
import com.example.android_project2.data.model.ItemCategory
import com.example.android_project2.data.model.ItemStatus
import com.example.android_project2.data.model.ItemType
import com.example.android_project2.data.repository.CampusRepository
import com.example.android_project2.data.repository.UserManager
import com.example.android_project2.databinding.ActivityPostItemBinding
import com.example.android_project2.util.NotificationHelper
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class PostItemActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPostItemBinding
    private val categories = ItemCategory.values().filter { it != ItemCategory.ALL }
    private val locations = CampusLocations.LOCATIONS
    private val safeSpots = CampusSafeSpots.SPOTS
    private var generatedAiTags = mutableListOf<String>()
    private var selectedImageUri: String? = null

    private val pickFromGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val savedFile = saveImageUriToInternalStorage(it)
            if (savedFile != null) {
                selectedImageUri = savedFile.absolutePath
                showPhotoPreview(savedFile.absolutePath)
                Toast.makeText(this, "Photo added!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Could not open selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let {
            val savedFile = saveBitmapToInternalStorage(it)
            if (savedFile != null) {
                selectedImageUri = savedFile.absolutePath
                showPhotoPreview(savedFile.absolutePath)
                Toast.makeText(this, "Photo captured!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)
        binding = ActivityPostItemBinding.inflate(layoutInflater)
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

        setupSpinners()
        setupListeners()
        prefillUserInfo()
    }

    private fun prefillUserInfo() {
        val user = UserManager.getCurrentUser(this)
        if (user != null) {
            val displayName = if (user.studentId.isNotEmpty()) "${user.name} (${user.studentId})" else user.name
            binding.etReporterName.setText(displayName)
            val contact = if (user.phone.isNotEmpty()) user.phone else user.email
            binding.etReporterContact.setText(contact)
        }
    }

    private fun setupSpinners() {
        // Location Spinner
        val locAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            locations
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerCampusLocation.adapter = locAdapter

        // Category Spinner
        val catNames = categories.map { "${it.emoji} ${it.displayName}" }
        val catAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            catNames
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerCategory.adapter = catAdapter

        // Safe Depository Spots Spinner
        val safeSpotAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            safeSpots
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerSafeLocation.adapter = safeSpotAdapter
    }

    private fun setupListeners() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })

        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Photo Upload Listeners
        binding.cardAddPhoto.setOnClickListener {
            showPhotoPickerDialog()
        }

        binding.btnChangePhoto.setOnClickListener {
            showPhotoPickerDialog()
        }

        binding.btnRemovePhoto.setOnClickListener {
            removePhoto()
        }

        // Toggle Lost vs Found
        binding.rgItemType.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == binding.rbFound.id) {
                binding.layoutSafeLocationContainer.visibility = View.VISIBLE
                binding.btnSubmitPost.text = "Publish Found Item Alert"
            } else {
                binding.layoutSafeLocationContainer.visibility = View.GONE
                binding.btnSubmitPost.text = "Publish Lost Item Alert"
            }
        }

        // AI Auto-Analyze Button
        binding.btnAiAutoAnalyze.setOnClickListener {
            runAiAnalysis()
        }

        // Submit Button
        binding.btnSubmitPost.setOnClickListener {
            submitPost()
        }
    }

    private fun showPhotoPickerDialog() {
        val options = arrayOf(
            "📷 Take Photo with Camera",
            "🖼️ Choose from Gallery / Files"
        )
        MaterialAlertDialogBuilder(this)
            .setTitle("Add Item Photo")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> takePhotoLauncher.launch(null)
                    1 -> pickFromGalleryLauncher.launch("image/*")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPhotoPreview(filePath: String) {
        val file = File(filePath)
        if (file.exists()) {
            binding.ivSelectedPhoto.setImageURI(Uri.fromFile(file))
            binding.cardAddPhoto.visibility = View.GONE
            binding.cardPhotoPreview.visibility = View.VISIBLE
        }
    }

    private fun removePhoto() {
        selectedImageUri = null
        binding.ivSelectedPhoto.setImageDrawable(null)
        binding.cardPhotoPreview.visibility = View.GONE
        binding.cardAddPhoto.visibility = View.VISIBLE
    }

    private fun saveImageUriToInternalStorage(uri: Uri): File? {
        return try {
            val inputStream = contentResolver.openInputStream(uri) ?: return null
            val file = File(filesDir, "item_photo_${System.currentTimeMillis()}.jpg")
            file.outputStream().use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun saveBitmapToInternalStorage(bitmap: Bitmap): File? {
        return try {
            val file = File(filesDir, "item_photo_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun runAiAnalysis() {
        val title = binding.etItemTitle.text.toString().trim()
        val desc = binding.etItemDescription.text.toString().trim()

        if (title.isEmpty() && desc.isEmpty()) {
            Toast.makeText(this, "Please enter a title or description first!", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnAiAutoAnalyze.isEnabled = false
        binding.btnAiAutoAnalyze.text = "Suggesting details..."

        lifecycleScope.launch {
            val result = CampusAiEngine.analyzeItemDescriptionWithQwen(this@PostItemActivity, title, desc)

            // 1. Auto-select category
            val catIndex = categories.indexOf(result.suggestedCategory)
            if (catIndex >= 0) {
                binding.spinnerCategory.setSelection(catIndex)
            }

            // 2. Display tags
            generatedAiTags.clear()
            generatedAiTags.addAll(result.aiTags)
            binding.tvAiGeneratedTags.visibility = View.VISIBLE
            binding.tvAiGeneratedTags.text = "Suggested Category: ${result.suggestedCategory.displayName}\nTags: ${result.aiTags.joinToString(", ")}"

            // 3. Auto-fill verification question if empty
            if (binding.etVerificationQuestion.text.isNullOrBlank()) {
                binding.etVerificationQuestion.setText(result.generatedVerificationQuestion)
            }

            binding.btnAiAutoAnalyze.isEnabled = true
            binding.btnAiAutoAnalyze.text = "✨ Auto-Fill Details"

            Toast.makeText(this@PostItemActivity, "Details auto-filled!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun submitPost() {
        val title = binding.etItemTitle.text.toString().trim()
        val desc = binding.etItemDescription.text.toString().trim()
        val reporterName = binding.etReporterName.text.toString().trim()
        val reporterContact = binding.etReporterContact.text.toString().trim()
        val question = binding.etVerificationQuestion.text.toString().trim()

        if (title.isEmpty()) {
            binding.tilTitle.error = "Title is required"
            return
        } else {
            binding.tilTitle.error = null
        }

        if (desc.isEmpty()) {
            binding.tilDescription.error = "Description is required"
            return
        } else {
            binding.tilDescription.error = null
        }

        if (reporterName.isEmpty()) {
            binding.tilReporterName.error = "Name is required"
            return
        } else {
            binding.tilReporterName.error = null
        }

        if (reporterContact.isEmpty()) {
            binding.tilReporterContact.error = "Contact is required"
            return
        } else {
            binding.tilReporterContact.error = null
        }

        val type = if (binding.rbFound.isChecked) ItemType.FOUND else ItemType.LOST
        val selectedLocation = locations[binding.spinnerCampusLocation.selectedItemPosition]
        val selectedCategory = categories[binding.spinnerCategory.selectedItemPosition]

        val safeLoc = if (type == ItemType.FOUND) {
            val spot = safeSpots[binding.spinnerSafeLocation.selectedItemPosition]
            val details = binding.etSafeLocationDetails.text.toString().trim()
            if (details.isNotEmpty()) "$spot ($details)" else spot
        } else null

        val currentDateStr = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())

        if (generatedAiTags.isEmpty()) {
            val autoAnalysis = CampusAiEngine.analyzeItemDescription(title, desc)
            generatedAiTags.addAll(autoAnalysis.aiTags)
        }

        val newItem = CampusItem(
            id = UUID.randomUUID().toString(),
            title = title,
            description = desc,
            category = selectedCategory,
            type = type,
            campusLocation = selectedLocation,
            datePosted = currentDateStr,
            safeLocation = safeLoc,
            reporterName = reporterName,
            reporterContact = reporterContact,
            status = ItemStatus.OPEN,
            imageUri = selectedImageUri,
            aiTags = generatedAiTags.toList(),
            claimVerificationQuestion = if (question.isNotEmpty()) question else CampusAiEngine.generateVerificationQuestion(title, selectedCategory, desc)
        )

        CampusRepository.addItem(newItem)
        NotificationHelper.broadcastNewItem(this, newItem)
        Toast.makeText(this, "Item published! Broadcast alert sent to all campus members 🔔", Toast.LENGTH_LONG).show()
        finish()
    }
}
