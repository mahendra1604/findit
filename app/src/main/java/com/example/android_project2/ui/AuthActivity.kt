package com.example.android_project2.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.example.android_project2.R
import com.example.android_project2.data.repository.UserManager
import com.example.android_project2.databinding.ActivityAuthBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding
    private var isSignUpMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, windowInsets ->
            val statusBars = windowInsets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
            binding.containerAuth.updatePadding(top = statusBars.top + 16)
            val navBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            binding.containerAuth.updatePadding(bottom = navBars.bottom + 16)
            windowInsets
        }
        ViewCompat.requestApplyInsets(binding.root)

        setupTabs()
        setupListeners()
    }

    private fun setupTabs() {
        binding.tabSignIn.setOnClickListener {
            switchToSignIn()
        }

        binding.tabSignUp.setOnClickListener {
            switchToSignUp()
        }
    }

    private fun switchToSignIn() {
        isSignUpMode = false
        val selectedBg = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
        val textSecondary = ContextCompat.getColor(this, R.color.text_secondary)
        val white = ContextCompat.getColor(this, R.color.white)

        binding.tabSignIn.background = selectedBg
        binding.tabSignIn.setTextColor(white)
        binding.tabSignUp.background = null
        binding.tabSignUp.setTextColor(textSecondary)

        binding.tilAuthName.visibility = View.GONE
        binding.tilAuthStudentId.visibility = View.GONE
        binding.tilAuthPhone.visibility = View.GONE
        binding.btnSubmitAuth.text = "Sign In to FindIt Campus"
    }

    private fun switchToSignUp() {
        isSignUpMode = true
        val selectedBg = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
        val textSecondary = ContextCompat.getColor(this, R.color.text_secondary)
        val white = ContextCompat.getColor(this, R.color.white)

        binding.tabSignUp.background = selectedBg
        binding.tabSignUp.setTextColor(white)
        binding.tabSignIn.background = null
        binding.tabSignIn.setTextColor(textSecondary)

        binding.tilAuthName.visibility = View.VISIBLE
        binding.tilAuthStudentId.visibility = View.VISIBLE
        binding.tilAuthPhone.visibility = View.VISIBLE
        binding.btnSubmitAuth.text = "Create Student Account"
    }

    private fun setupListeners() {
        // Google Sign-In
        binding.btnGoogleSignIn.setOnClickListener {
            showGoogleAccountPicker()
        }

        // Email / Password Submit
        binding.btnSubmitAuth.setOnClickListener {
            handleEmailAuth()
        }

        // Browse as Guest
        binding.tvContinueAsGuest.setOnClickListener {
            UserManager.continueAsGuest(this)
            navigateToMain()
        }
    }

    private fun showGoogleAccountPicker() {
        val googleAccounts = arrayOf(
            "Mahendra Kumar (mahendra.k@campus.edu)",
            "Aarav Sharma (aarav.cs24@university.ac.in)",
            "Ananya Patel (ananya.ee25@campus.edu)",
            "➕ Use another Google account"
        )

        MaterialAlertDialogBuilder(this)
            .setTitle("Choose Google Account")
            .setItems(googleAccounts) { _, which ->
                when (which) {
                    0 -> {
                        UserManager.signInWithGoogle(this, "Mahendra Kumar", "mahendra.k@campus.edu", "CS-2024-001")
                        Toast.makeText(this, "Signed in as Mahendra Kumar via Google", Toast.LENGTH_SHORT).show()
                        navigateToMain()
                    }
                    1 -> {
                        UserManager.signInWithGoogle(this, "Aarav Sharma", "aarav.cs24@university.ac.in", "CS-2024-042")
                        Toast.makeText(this, "Signed in as Aarav Sharma via Google", Toast.LENGTH_SHORT).show()
                        navigateToMain()
                    }
                    2 -> {
                        UserManager.signInWithGoogle(this, "Ananya Patel", "ananya.ee25@campus.edu", "EE-2025-110")
                        Toast.makeText(this, "Signed in as Ananya Patel via Google", Toast.LENGTH_SHORT).show()
                        navigateToMain()
                    }
                    3 -> {
                        showCustomGoogleLoginDialog()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCustomGoogleLoginDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 16)
        }

        val etGoogleName = EditText(this).apply {
            hint = "Your Full Name"
        }
        val etGoogleEmail = EditText(this).apply {
            hint = "Google / Campus Email (e.g. name@gmail.com)"
        }

        layout.addView(etGoogleName)
        layout.addView(etGoogleEmail)

        MaterialAlertDialogBuilder(this)
            .setTitle("Google Account Sign In")
            .setView(layout)
            .setPositiveButton("Sign In") { _, _ ->
                val name = etGoogleName.text.toString().trim()
                val email = etGoogleEmail.text.toString().trim()
                if (email.isNotEmpty()) {
                    val finalName = if (name.isNotEmpty()) name else email.substringBefore("@")
                    UserManager.signInWithGoogle(this, finalName, email)
                    Toast.makeText(this, "Signed in with Google successfully!", Toast.LENGTH_SHORT).show()
                    navigateToMain()
                } else {
                    Toast.makeText(this, "Email is required", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun handleEmailAuth() {
        val email = binding.etAuthEmail.text.toString().trim()
        val password = binding.etAuthPassword.text.toString().trim()

        if (isSignUpMode) {
            val name = binding.etAuthName.text.toString().trim()
            val studentId = binding.etAuthStudentId.text.toString().trim()
            val phone = binding.etAuthPhone.text.toString().trim()

            if (name.isEmpty()) {
                binding.tilAuthName.error = "Name is required"
                return
            } else binding.tilAuthName.error = null

            if (studentId.isEmpty()) {
                binding.tilAuthStudentId.error = "Student ID is required"
                return
            } else binding.tilAuthStudentId.error = null

            if (email.isEmpty()) {
                binding.tilAuthEmail.error = "Email is required"
                return
            } else binding.tilAuthEmail.error = null

            if (password.length < 4) {
                binding.tilAuthPassword.error = "Password must be at least 4 characters"
                return
            } else binding.tilAuthPassword.error = null

            val result = UserManager.registerWithEmail(this, name, email, studentId, phone, password)
            result.onSuccess {
                Toast.makeText(this, "Account created! Welcome, ${it.name}", Toast.LENGTH_SHORT).show()
                navigateToMain()
            }.onFailure {
                Toast.makeText(this, it.message ?: "Registration failed", Toast.LENGTH_SHORT).show()
            }
        } else {
            if (email.isEmpty()) {
                binding.tilAuthEmail.error = "Email is required"
                return
            } else binding.tilAuthEmail.error = null

            if (password.isEmpty()) {
                binding.tilAuthPassword.error = "Password is required"
                return
            } else binding.tilAuthPassword.error = null

            val result = UserManager.loginWithEmail(this, email, password)
            result.onSuccess {
                Toast.makeText(this, "Welcome back, ${it.name}!", Toast.LENGTH_SHORT).show()
                navigateToMain()
            }.onFailure {
                Toast.makeText(this, it.message ?: "Sign in failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(intent)
        finish()
    }
}
