package com.example.android_project2.ui

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.android_project2.R
import com.example.android_project2.ai.CampusAiEngine
import com.example.android_project2.ai.QwenConfig
import com.example.android_project2.data.model.AuthProvider
import com.example.android_project2.data.model.CampusItem
import com.example.android_project2.data.model.CampusLocations
import com.example.android_project2.data.model.ChatMessage
import com.example.android_project2.data.model.ItemCategory
import com.example.android_project2.data.model.ItemType
import com.example.android_project2.data.model.SenderType
import com.example.android_project2.data.model.UserProfile
import com.example.android_project2.data.repository.CampusRepository
import com.example.android_project2.data.repository.UserManager
import com.example.android_project2.databinding.ActivityMainBinding
import com.example.android_project2.databinding.DialogNotificationsBinding
import com.example.android_project2.databinding.DialogUserProfileBinding
import com.example.android_project2.ui.adapter.AiMatchAdapter
import com.example.android_project2.ui.adapter.CampusFeedAdapter
import com.example.android_project2.ui.adapter.ChatAdapter
import com.example.android_project2.ui.adapter.NotificationAdapter
import com.example.android_project2.util.NotificationHelper
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private lateinit var feedAdapter: CampusFeedAdapter
    private lateinit var aiMatchAdapter: AiMatchAdapter
    private lateinit var chatAdapter: ChatAdapter

    private var currentTypeFilter: ItemType? = null
    private var currentCategoryFilter: ItemCategory = ItemCategory.ALL
    private var currentLocationFilter: String? = null
    private var currentSearchQuery: String = ""

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Toast.makeText(this, "Campus broadcast alerts enabled!", Toast.LENGTH_SHORT).show()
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
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, windowInsets ->
            val statusBars = windowInsets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
            binding.appBarLayout.updatePadding(top = statusBars.top)
            windowInsets
        }
        ViewCompat.requestApplyInsets(binding.root)

        setupRecyclerViews()
        setupBottomNavigation()
        setupFiltersAndSearch()
        setupAiChat()
        setupBackNavigation()

        NotificationHelper.initChannel(this)
        requestNotificationPermission()

        updateUserHeader()
        updateNotificationBadge()

        loadFeedData()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestNotificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun updateUserHeader() {
        val user = UserManager.getCurrentUser(this)
        if (user != null && user.provider != AuthProvider.GUEST) {
            binding.tvUserInitials.text = UserManager.getUserInitials(user.name)
            binding.btnUserProfile.setBackgroundResource(R.drawable.bg_chip_selected)
        } else {
            binding.tvUserInitials.text = "👤"
            binding.btnUserProfile.setBackgroundResource(R.drawable.bg_chip_unselected)
        }
    }

    private fun updateNotificationBadge() {
        val unread = CampusRepository.getUnreadNotificationCount()
        if (unread > 0) {
            binding.tvNotificationBadge.visibility = View.VISIBLE
            binding.tvNotificationBadge.text = unread.toString()
        } else {
            binding.tvNotificationBadge.visibility = View.GONE
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.bottomNav.selectedItemId != R.id.nav_feed) {
                    binding.bottomNav.selectedItemId = R.id.nav_feed
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        updateUserHeader()
        updateNotificationBadge()
        loadFeedData()
        loadAiMatches()
    }

    private fun setupRecyclerViews() {
        // Feed Adapter
        feedAdapter = CampusFeedAdapter { item ->
            openItemDetails(item)
        }
        binding.rvCampusFeed.layoutManager = LinearLayoutManager(this)
        binding.rvCampusFeed.adapter = feedAdapter

        // AI Matchmaker Adapter
        aiMatchAdapter = AiMatchAdapter { item ->
            openItemDetails(item)
        }
        binding.rvAiMatches.layoutManager = LinearLayoutManager(this)
        binding.rvAiMatches.adapter = aiMatchAdapter

        // AI Chat Adapter
        chatAdapter = ChatAdapter { item ->
            openItemDetails(item)
        }
        binding.rvAiChat.layoutManager = LinearLayoutManager(this)
        binding.rvAiChat.adapter = chatAdapter

        // Initial welcome chat message
        chatAdapter.addMessage(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                text = "Hello! 👋 I'm your Campus Assistant.\n\nI can help you locate lost items across campus, check where found items are safely deposited, guide you to the security office, or help you post reports. What can I help you find today?",
                sender = SenderType.CAMPUS_AI,
                modelName = "Campus Assistant"
            )
        )
    }

    private fun setupBottomNavigation() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_feed -> {
                    showFeedTab()
                    true
                }
                R.id.nav_post -> {
                    startActivity(Intent(this, PostItemActivity::class.java))
                    false
                }
                R.id.nav_ai_match -> {
                    showAiMatchTab()
                    true
                }
                R.id.nav_ai_assistant -> {
                    showAiAssistantTab()
                    true
                }
                else -> false
            }
        }
    }

    private fun showFeedTab() {
        binding.layoutDefaultHeaderRow.visibility = View.VISIBLE
        binding.layoutChatHeaderRow.visibility = View.GONE
        binding.layoutFeedView.visibility = View.VISIBLE
        binding.layoutAiMatchView.visibility = View.GONE
        binding.layoutAiAssistantView.visibility = View.GONE
        binding.layoutSearchBar.visibility = View.VISIBLE
        binding.scrollFilters.visibility = View.VISIBLE
        loadFeedData()
    }

    private fun showAiMatchTab() {
        binding.layoutDefaultHeaderRow.visibility = View.VISIBLE
        binding.layoutChatHeaderRow.visibility = View.GONE
        binding.layoutFeedView.visibility = View.GONE
        binding.layoutAiMatchView.visibility = View.VISIBLE
        binding.layoutAiAssistantView.visibility = View.GONE
        binding.layoutSearchBar.visibility = View.GONE
        binding.scrollFilters.visibility = View.GONE
        loadAiMatches()
    }

    private fun showAiAssistantTab() {
        binding.layoutDefaultHeaderRow.visibility = View.GONE
        binding.layoutChatHeaderRow.visibility = View.VISIBLE
        binding.layoutFeedView.visibility = View.GONE
        binding.layoutAiMatchView.visibility = View.GONE
        binding.layoutAiAssistantView.visibility = View.VISIBLE
        binding.layoutSearchBar.visibility = View.GONE
        binding.scrollFilters.visibility = View.GONE
    }

    private fun setupFiltersAndSearch() {
        // Notification Bell
        binding.btnNotificationBell.setOnClickListener {
            showNotificationsDialog()
        }

        // User Profile
        binding.btnUserProfile.setOnClickListener {
            val user = UserManager.getCurrentUser(this)
            if (user != null && user.provider != AuthProvider.GUEST) {
                showUserProfileDialog(user)
            } else {
                startActivity(Intent(this, AuthActivity::class.java))
            }
        }

        // Quick Match header button
        binding.btnQuickAiMatch.setOnClickListener {
            binding.bottomNav.selectedItemId = R.id.nav_ai_match
        }

        // Chip All
        binding.chipFilterAll.setOnClickListener {
            currentTypeFilter = null
            updateChipStyles(selectedChip = binding.chipFilterAll)
            loadFeedData()
        }

        // Chip Lost
        binding.chipFilterLost.setOnClickListener {
            currentTypeFilter = ItemType.LOST
            updateChipStyles(selectedChip = binding.chipFilterLost)
            loadFeedData()
        }

        // Chip Found
        binding.chipFilterFound.setOnClickListener {
            currentTypeFilter = ItemType.FOUND
            updateChipStyles(selectedChip = binding.chipFilterFound)
            loadFeedData()
        }

        // Category Picker Dialog
        binding.chipFilterCategory.setOnClickListener {
            showCategoryPickerDialog()
        }

        // Location Picker Dialog
        binding.chipFilterLocation.setOnClickListener {
            showLocationPickerDialog()
        }

        // Live Search
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                currentSearchQuery = s?.toString()?.trim() ?: ""
                binding.ivClearSearch.visibility = if (currentSearchQuery.isNotEmpty()) View.VISIBLE else View.GONE
                loadFeedData()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.ivClearSearch.setOnClickListener {
            binding.etSearch.setText("")
        }
    }

    private fun updateChipStyles(selectedChip: View) {
        val unselectedBg = ContextCompat.getDrawable(this, R.drawable.bg_chip_unselected)
        val selectedBg = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
        val textSecondary = ContextCompat.getColor(this, R.color.text_secondary)
        val white = ContextCompat.getColor(this, R.color.white)

        binding.chipFilterAll.background = unselectedBg
        binding.chipFilterAll.setTextColor(textSecondary)
        binding.chipFilterLost.background = unselectedBg
        binding.chipFilterLost.setTextColor(textSecondary)
        binding.chipFilterFound.background = unselectedBg
        binding.chipFilterFound.setTextColor(textSecondary)

        selectedChip.background = selectedBg
        (selectedChip as? android.widget.TextView)?.setTextColor(white)
    }

    private fun showCategoryPickerDialog() {
        val categories = ItemCategory.values()
        val names = categories.map { "${it.emoji} ${it.displayName}" }.toTypedArray()

        MaterialAlertDialogBuilder(this)
            .setTitle("Filter by Category")
            .setItems(names) { _, which ->
                currentCategoryFilter = categories[which]
                binding.chipFilterCategory.text = if (currentCategoryFilter == ItemCategory.ALL) {
                    "🏷️ Category ▾"
                } else {
                    "${currentCategoryFilter.emoji} ${currentCategoryFilter.displayName}"
                }
                loadFeedData()
            }
            .show()
    }

    private fun showLocationPickerDialog() {
        val locations = listOf("All Campus Locations") + CampusLocations.LOCATIONS
        MaterialAlertDialogBuilder(this)
            .setTitle("Filter by Campus Location")
            .setItems(locations.toTypedArray()) { _, which ->
                currentLocationFilter = if (which == 0) null else locations[which]
                binding.chipFilterLocation.text = if (currentLocationFilter == null) {
                    "📍 Location ▾"
                } else {
                    "📍 $currentLocationFilter"
                }
                loadFeedData()
            }
            .show()
    }

    private fun loadFeedData() {
        val items = CampusRepository.filterItems(
            type = currentTypeFilter,
            category = currentCategoryFilter,
            location = currentLocationFilter,
            searchQuery = currentSearchQuery
        )

        feedAdapter.submitList(items)

        binding.tvItemCount.text = "Showing ${items.size} campus item(s)"

        if (items.isEmpty()) {
            binding.layoutEmptyFeed.visibility = View.VISIBLE
            binding.rvCampusFeed.visibility = View.GONE
        } else {
            binding.layoutEmptyFeed.visibility = View.GONE
            binding.rvCampusFeed.visibility = View.VISIBLE
        }
    }

    private fun loadAiMatches() {
        val matches = CampusRepository.getAiMatches()
        aiMatchAdapter.submitList(matches)
    }

    private fun setupAiChat() {
        binding.btnSendChat.setOnClickListener {
            val text = binding.etChatInput.text.toString().trim()
            if (text.isNotEmpty()) {
                handleUserChatMessage(text)
                binding.etChatInput.setText("")
            }
        }

        binding.btnClearChat.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Restart Conversation?")
                .setMessage("This will clear chat history and restart a fresh session with the Campus Assistant.")
                .setPositiveButton("Restart") { _, _ ->
                    chatAdapter.clearMessages()
                    chatAdapter.addMessage(
                        ChatMessage(
                            id = UUID.randomUUID().toString(),
                            text = "Conversation restarted! 👋 I'm ready to help you with campus lost and found items. What would you like to ask?",
                            sender = SenderType.CAMPUS_AI,
                            modelName = "Campus Assistant"
                        )
                    )
                    Toast.makeText(this, "Chat restarted!", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.quickPrompt1.setOnClickListener {
            handleUserChatMessage("Lost keys near Library")
        }

        binding.quickPrompt2.setOnClickListener {
            handleUserChatMessage("Where is security office?")
        }

        binding.quickPrompt3.setOnClickListener {
            handleUserChatMessage("How to claim an item?")
        }

        binding.quickPrompt4.setOnClickListener {
            handleUserChatMessage("Lost laptop in Block C")
        }

        binding.quickPrompt5.setOnClickListener {
            handleUserChatMessage("Found student ID card")
        }
    }

    private fun handleUserChatMessage(query: String) {
        // 1. Add User Message
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            text = query,
            sender = SenderType.USER
        )
        chatAdapter.addMessage(userMsg)
        binding.rvAiChat.smoothScrollToPosition(chatAdapter.itemCount - 1)

        // 2. Show typing indicator & progress
        binding.btnSendChat.visibility = View.GONE
        binding.progressChatLoading.visibility = View.VISIBLE
        chatAdapter.showTyping("Campus Assistant")
        binding.rvAiChat.smoothScrollToPosition(chatAdapter.itemCount - 1)

        // 3. Process Query with Assistant
        lifecycleScope.launch {
            val allItems = CampusRepository.getAllItems()
            val history = chatAdapter.getRecentMessages(limit = 6)
            val aiResponse = CampusAiEngine.answerQueryWithQwen(this@MainActivity, query, history, allItems)

            chatAdapter.removeTyping()

            val aiMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                text = aiResponse.text,
                sender = SenderType.CAMPUS_AI,
                relatedItems = aiResponse.matchedItems,
                modelName = "Campus Assistant"
            )
            chatAdapter.addMessage(aiMsg)
            binding.rvAiChat.smoothScrollToPosition(chatAdapter.itemCount - 1)

            binding.progressChatLoading.visibility = View.GONE
            binding.btnSendChat.visibility = View.VISIBLE
        }
    }

    private fun showQwenModelConfigDialog() {
        val options = arrayOf(
            "⚡ Free Cloud LLM (Instant - No API Key Needed)",
            "🚀 Qwen 2.5 Cloud (OpenRouter: qwen-2.5-7b-instruct)",
            "💻 Qwen Local (Ollama: http://10.0.2.2:11434)",
            "📱 On-Device Smart AI (Offline)",
            "⚙️ Custom Endpoint & Model"
        )

        MaterialAlertDialogBuilder(this)
            .setTitle("🤖 Choose AI / LLM Model")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        QwenConfig.setEnabled(this, true)
                        QwenConfig.setActivePreset(this, QwenConfig.PRESET_FREE_CLOUD)
                        QwenConfig.setEndpoint(this, QwenConfig.DEFAULT_FREE_CLOUD_ENDPOINT)
                        QwenConfig.setModel(this, QwenConfig.DEFAULT_MODEL)
                        Toast.makeText(this, "Active: Cloud Model Ready!", Toast.LENGTH_SHORT).show()
                    }
                    1 -> {
                        QwenConfig.setEnabled(this, true)
                        QwenConfig.setActivePreset(this, QwenConfig.PRESET_OPENROUTER)
                        QwenConfig.setEndpoint(this, QwenConfig.DEFAULT_OPENROUTER_ENDPOINT)
                        QwenConfig.setModel(this, "qwen/qwen-2.5-7b-instruct")
                        askForApiKey()
                    }
                    2 -> {
                        QwenConfig.setEnabled(this, true)
                        QwenConfig.setActivePreset(this, QwenConfig.PRESET_OLLAMA)
                        QwenConfig.setEndpoint(this, QwenConfig.DEFAULT_OLLAMA_ENDPOINT)
                        QwenConfig.setModel(this, "qwen2.5:7b")
                        Toast.makeText(this, "Set to Local Model (http://10.0.2.2:11434)!", Toast.LENGTH_SHORT).show()
                    }
                    3 -> {
                        QwenConfig.setEnabled(this, false)
                        QwenConfig.setActivePreset(this, QwenConfig.PRESET_OFFLINE)
                        Toast.makeText(this, "Switched to On-Device Mode!", Toast.LENGTH_SHORT).show()
                    }
                    4 -> {
                        showCustomEndpointDialog()
                    }
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun askForApiKey() {
        val input = EditText(this).apply {
            hint = "sk-or-v1-..."
            setText(QwenConfig.getApiKey(this@MainActivity))
            setPadding(40, 28, 40, 28)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Enter Qwen Cloud API Key")
            .setMessage("Paste your OpenRouter / DashScope API key (leave empty if not needed):")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val key = input.text.toString().trim()
                QwenConfig.setApiKey(this, key)
                Toast.makeText(this, "Qwen Cloud configured successfully!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCustomEndpointDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 16)
        }

        val etEndpoint = EditText(this).apply {
            hint = "API URL (e.g. http://10.0.2.2:11434/v1/chat/completions)"
            setText(QwenConfig.getEndpoint(this@MainActivity))
        }
        val etModel = EditText(this).apply {
            hint = "Model (e.g. qwen2.5:7b or qwen2.5-coder)"
            setText(QwenConfig.getModel(this@MainActivity))
        }

        layout.addView(etEndpoint)
        layout.addView(etModel)

        MaterialAlertDialogBuilder(this)
            .setTitle("Custom Qwen / LLM Endpoint")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                QwenConfig.setEnabled(this, true)
                QwenConfig.setActivePreset(this, QwenConfig.PRESET_CUSTOM)
                QwenConfig.setEndpoint(this, etEndpoint.text.toString().trim())
                QwenConfig.setModel(this, etModel.text.toString().trim())
                Toast.makeText(this, "Custom model settings saved!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openItemDetails(item: CampusItem) {
        val intent = Intent(this, ItemDetailActivity::class.java).apply {
            putExtra(ItemDetailActivity.EXTRA_ITEM_ID, item.id)
        }
        startActivity(intent)
    }

    private fun showNotificationsDialog() {
        val dialogBinding = DialogNotificationsBinding.inflate(LayoutInflater.from(this))
        val notifications = CampusRepository.getNotifications()

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .setPositiveButton("Close", null)
            .create()

        val adapter = NotificationAdapter { notif ->
            CampusRepository.markNotificationAsRead(notif.id)
            updateNotificationBadge()
            dialog.dismiss()
            val item = CampusRepository.getItemById(notif.itemId)
            if (item != null) {
                openItemDetails(item)
            } else {
                Toast.makeText(this, "Item details no longer available", Toast.LENGTH_SHORT).show()
            }
        }

        dialogBinding.rvNotifications.layoutManager = LinearLayoutManager(this)
        dialogBinding.rvNotifications.adapter = adapter
        adapter.submitList(notifications)

        if (notifications.isEmpty()) {
            dialogBinding.tvEmptyNotifications.visibility = View.VISIBLE
            dialogBinding.rvNotifications.visibility = View.GONE
        } else {
            dialogBinding.tvEmptyNotifications.visibility = View.GONE
            dialogBinding.rvNotifications.visibility = View.VISIBLE
        }

        dialogBinding.btnMarkAllRead.setOnClickListener {
            CampusRepository.markAllNotificationsAsRead()
            updateNotificationBadge()
            adapter.submitList(CampusRepository.getNotifications())
            Toast.makeText(this, "All notifications marked as read", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun showUserProfileDialog(user: UserProfile) {
        val dialogBinding = DialogUserProfileBinding.inflate(LayoutInflater.from(this))
        dialogBinding.tvProfileInitials.text = UserManager.getUserInitials(user.name)
        dialogBinding.tvProfileName.text = user.name
        dialogBinding.tvProfileEmail.text = user.email
        dialogBinding.tvProfileStudentId.text = if (user.studentId.isNotEmpty()) user.studentId else "Campus Member"
        dialogBinding.tvProfilePhone.text = if (user.phone.isNotEmpty()) user.phone else "Not Provided"

        val providerText = when (user.provider) {
            AuthProvider.GOOGLE -> "✓ Google Account Verified"
            AuthProvider.EMAIL -> "✓ Student Account Verified"
            AuthProvider.GUEST -> "Guest Visitor"
        }
        dialogBinding.tvProfileProviderBadge.text = providerText

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .setPositiveButton("Close", null)
            .create()

        dialogBinding.btnSignOut.setOnClickListener {
            UserManager.signOut(this)
            updateUserHeader()
            dialog.dismiss()
            Toast.makeText(this, "Signed out of FindIt Campus", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, AuthActivity::class.java))
        }

        dialog.show()
    }
}
