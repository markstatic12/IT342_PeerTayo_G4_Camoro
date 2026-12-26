package com.example.peertayo_mobile.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import com.example.peertayo_mobile.ui.vm
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.peertayo_mobile.auth.login.LoginActivity
import com.example.peertayo_mobile.auth.register.RegisterActivity
import com.example.peertayo_mobile.dashboard.DashboardActivity
import com.example.peertayo_mobile.data.local.SessionManager
import com.example.peertayo_mobile.databinding.ActivityAuthBinding
import com.example.peertayo_mobile.landing.LandingActivity
import com.example.peertayo_mobile.ui.*
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes

/** What the sign-in and sign-up screens share: the ID card, the tabs, Google, and what happens after. */
abstract class AuthActivity(private val signingUp: Boolean) : AppCompatActivity() {
    protected lateinit var ui: ActivityAuthBinding
    protected val viewModel: AuthViewModel by vm()

    protected abstract val submitLabel: String
    protected abstract val busyLabel: String
    protected abstract fun submit()

    private val google = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        try {
            val token = GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java).idToken
            if (token != null) viewModel.google(token) else viewModel.refuse(GOOGLE_FAILED)
        } catch (e: ApiException) {
            if (e.statusCode != SIGN_IN_CANCELLED && e.statusCode != CommonStatusCodes.CANCELED) viewModel.refuse(GOOGLE_FAILED)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(ui.root)

        ui.names.isVisible = signingUp
        ui.tabLogin.isSelected = !signingUp
        ui.tabRegister.isSelected = signingUp
        ui.submit.text = submitLabel
        ui.pass.setUp(signingUp)
        ui.email.value = savedInstanceState?.getString(EMAIL) ?: intent.getStringExtra(EMAIL).orEmpty()

        val fields = listOf(ui.firstName, ui.lastName, ui.email, ui.password)
        fields.forEach { it.onChange { fillPass() } }
        ui.password.input.setOnFocusChangeListener { _, focused -> ui.pass.look(!focused) }
        fillPass()

        (if (signingUp) ui.tabLogin else ui.tabRegister).setOnClickListener {
            startActivity(Intent(this, if (signingUp) LoginActivity::class.java else RegisterActivity::class.java).putExtra(EMAIL, ui.email.value))
            finish()
        }
        ui.back.setOnClickListener { goBack() }
        ui.submit.setOnClickListener { currentFocus?.hideKeyboard(); submit() }
        ui.password.onDone { currentFocus?.hideKeyboard(); submit() }
        ui.google.setOnClickListener {
            val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestIdToken(WEB_CLIENT_ID).requestEmail().requestProfile().build()
            google.launch(GoogleSignIn.getClient(this, options).signInIntent)
        }
        viewModel.state.observe(this, ::render)
        ui.form.fadeIn()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(EMAIL, ui.email.value)
    }

    override fun onDestroy() {
        super.onDestroy()
        ui.notice.removeCallbacks(explainWait)
    }

    private fun goBack() {
        if (isTaskRoot) open<LandingActivity>()
        finish()
    }

    private fun fillPass() {
        val name = listOf(ui.firstName.value, ui.lastName.value).filter { it.isNotBlank() }.joinToString(" ")
        val email = ui.email.value.trim()
        val filled = listOf(ui.email.value.contains(Regex("^\\s*\\S+@\\S+\\.\\S+\\s*$")), if (signingUp) ui.password.value.length >= 6 else ui.password.value.isNotEmpty())
        ui.pass.show(name, email, if (signingUp) listOf(ui.firstName.value.isNotBlank(), ui.lastName.value.isNotBlank()) + filled else filled)
    }

    private val explainWait = Runnable { ui.notice.show(NoticeView.Kind.BLUE, WaitView.WAKING, WaitView.WAKING_WHY) }

    private fun render(state: AuthState) {
        val working = state == AuthState.Working
        ui.notice.removeCallbacks(explainWait)
        ui.submit.setBusy(working, if (working) busyLabel else submitLabel)
        ui.google.isEnabled = !working
        when (state) {
            is AuthState.Refused -> complain(state.message)
            is AuthState.SignedIn -> {
                SessionManager(this).save(state.response)
                startActivity(Intent(this, DashboardActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            }
            AuthState.Working -> { ui.notice.isVisible = false; ui.notice.postDelayed(explainWait, WaitView.SLOW) }
            AuthState.Idle -> Unit
        }
    }

    protected fun complain(message: String) {
        ui.notice.show(NoticeView.Kind.RED, null, message)
        ui.pass.slip()
    }

    companion object {
        private const val EMAIL = "email"
        private const val SIGN_IN_CANCELLED = 12501
        private const val GOOGLE_FAILED = "Google sign-in didn’t work. Try again, or use your email and password."
        private const val WEB_CLIENT_ID = "483611707223-7t1djq3kppndrfrp08krvep4uadnsbbn.apps.googleusercontent.com"
    }
}
