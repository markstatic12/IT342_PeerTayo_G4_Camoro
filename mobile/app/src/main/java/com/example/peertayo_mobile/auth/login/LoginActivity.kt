package com.example.peertayo_mobile.auth.login

import android.os.Bundle
import com.example.peertayo_mobile.auth.AuthActivity
import com.example.peertayo_mobile.ui.NoticeView

class LoginActivity : AuthActivity(signingUp = false) {
    override val submitLabel = "Sign in"
    override val busyLabel = "Signing in"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui.title.text = "Back to your group"
        ui.sub.text = "Sign in to rate groupmates and see your results."
        if (intent.getBooleanExtra(EXTRA_EXPIRED, false)) {
            ui.notice.show(NoticeView.Kind.YELLOW, null, "You were signed out after a while away. Sign in again to continue.")
        }
    }

    override fun submit() {
        val email = ui.email.value.trim()
        val password = ui.password.value
        if (email.isEmpty()) return ui.email.say("Enter your email.")
        if (password.isEmpty()) return ui.password.say("Enter your password.")
        viewModel.login(email, password)
    }

    companion object {
        const val EXTRA_EXPIRED = "expired"
    }
}
