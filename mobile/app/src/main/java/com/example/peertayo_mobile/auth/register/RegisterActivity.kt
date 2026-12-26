package com.example.peertayo_mobile.auth.register

import android.os.Bundle
import com.example.peertayo_mobile.auth.AuthActivity

class RegisterActivity : AuthActivity(signingUp = true) {
    override val submitLabel = "Create account"
    override val busyLabel = "Creating account"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui.title.text = "First, who are you?"
        ui.sub.text = "Use the name your groupmates know. They’ll see it on their forms."
        ui.password.setHint(HINT)
        ui.password.onChange { typed ->
            val left = 6 - typed.length
            ui.password.setHint(if (left in 1..5) "$left more to go" else HINT)
        }
    }

    override fun submit() {
        val first = ui.firstName.value.trim()
        val last = ui.lastName.value.trim()
        val email = ui.email.value.trim()
        if (first.isEmpty()) return ui.firstName.say("Enter your first name.")
        if (last.isEmpty()) return ui.lastName.say("Enter your last name.")
        if (email.isEmpty()) return ui.email.say("Enter your email.")
        if (ui.password.value.length < 6) return ui.password.say("Use at least 6 characters.")
        viewModel.register(first, last, email, ui.password.value)
    }

    private companion object { const val HINT = "At least 6 characters" }
}
