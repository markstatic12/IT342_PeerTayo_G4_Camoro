package com.example.peertayo_mobile.dashboard

import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.peertayo_mobile.data.api.RetrofitClient
import com.example.peertayo_mobile.data.local.SessionManager
import com.example.peertayo_mobile.data.repository.AuthRepository
import com.example.peertayo_mobile.evaluation.CreateEvaluationActivity
import com.example.peertayo_mobile.ui.confirm
import com.example.peertayo_mobile.ui.open
import com.example.peertayo_mobile.ui.toast
import kotlinx.coroutines.launch

/** Turns on the Forms page for someone who only rates so far, then starts their first form. */
fun AppCompatActivity.offerToMakeForms() = confirm(
    title = "Send your own forms",
    body = "Teachers and group leaders use this to choose who rates whom, set the deadline, and see everyone’s results.\n\nIt adds a Forms page to your account. Forms sent to you still work the same way.",
    yes = "Turn on and make a form", no = "Not now"
) {
    lifecycleScope.launch {
        AuthRepository(RetrofitClient.authApi).promoteToFacilitator()
            .onSuccess { auth -> auth?.let { SessionManager(this@offerToMakeForms).save(it) }; open<CreateEvaluationActivity>() }
            .onFailure { toast(it.message.orEmpty(), error = true) }
    }
}
