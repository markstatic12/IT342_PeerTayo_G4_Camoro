package com.example.peertayo_mobile.settings

import android.os.Bundle
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.dashboard.offerToMakeForms
import com.example.peertayo_mobile.data.model.AuthResponse
import com.example.peertayo_mobile.data.model.ChangePasswordRequest
import com.example.peertayo_mobile.data.model.NotificationPreferences
import com.example.peertayo_mobile.data.model.UpdateProfileRequest
import com.example.peertayo_mobile.data.repository.EvaluationRepository
import com.example.peertayo_mobile.databinding.ContentSettingsBinding
import com.example.peertayo_mobile.ui.*
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.launch

class SettingsViewModel : ViewModel() {
    private val repository = EvaluationRepository()
    private val _prefs = MutableLiveData<Load<NotificationPreferences>>()
    val prefs: LiveData<Load<NotificationPreferences>> = _prefs
    /** What is being saved right now: "details", "password", or nothing. */
    val busy = MutableLiveData<String?>()

    init { loadPrefs() }

    fun loadPrefs() = viewModelScope.launch {
        _prefs.value = Load.Waiting
        val result = repository.getPreferences()
        _prefs.value = result.getOrNull()?.let { Load.Ready(it) } ?: Load.Failed(result.exceptionOrNull()?.message ?: "Check your connection, then try again.")
    }

    fun savePrefs(next: NotificationPreferences, onFailed: (String) -> Unit) = viewModelScope.launch {
        val before = _prefs.value
        _prefs.value = Load.Ready(next)
        repository.updatePreferences(next).onFailure { _prefs.value = before!!; onFailed(it.message.orEmpty()) }
    }

    fun saveDetails(request: UpdateProfileRequest, onDone: (Result<AuthResponse?>) -> Unit) = run("details", { repository.updateProfile(request) }, onDone)
    fun savePassword(request: ChangePasswordRequest, onDone: (Result<Any?>) -> Unit) = run("password", { repository.changePassword(request) }, onDone)

    private fun <T> run(what: String, work: suspend () -> Result<T>, onDone: (Result<T>) -> Unit) = viewModelScope.launch {
        busy.value = what
        val result = work()
        busy.value = null
        onDone(result)
    }
}

class SettingsActivity : ScreenActivity() {
    override val guideId = "settings"
    private lateinit var ui: ContentSettingsBinding
    private val viewModel: SettingsViewModel by vm()

    private class Pref(val label: String, val maker: Boolean = false, val read: (NotificationPreferences) -> Boolean, val write: NotificationPreferences.(Boolean) -> NotificationPreferences)

    private val prefs = listOf(
        Pref("Someone sends me a form", read = { it.evaluationAssigned }) { copy(evaluationAssigned = it) },
        Pref("A deadline is close and I still have people to rate", read = { it.deadlineReminder }) { copy(deadlineReminder = it) },
        Pref("My results are released", read = { it.resultsPublished }) { copy(resultsPublished = it) },
        Pref("My form was sent", maker = true, read = { it.formCreated }) { copy(formCreated = it) },
        Pref("Someone submits a rating on my form", maker = true, read = { it.submissionReceived }) { copy(submissionReceived = it) },
        Pref("News about PeerTayo itself", read = { it.systemAnnouncements }) { copy(systemAnnouncements = it) }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        frame.heading.text = "Settings"
        ui = ContentSettingsBinding.inflate(layoutInflater).also { content(it.root) }
        ui.firstName.value = session.getFirstName(); ui.lastName.value = session.getLastName(); ui.email.value = session.getEmail()
        listOf(ui.firstName, ui.lastName, ui.email, ui.current, ui.next).forEach { it.onChange { showButtons() } }
        ui.saveDetails.setOnClickListener { saveDetails() }
        ui.savePassword.setOnClickListener { savePassword() }
        ui.makeForm.setOnClickListener { offerToMakeForms() }
        ui.prefsRetry.setOnClickListener { viewModel.loadPrefs() }
        viewModel.busy.observe(this) { showButtons() }
        showButtons()

        val mine = prefs.filter { session.isFacilitator() || !it.maker }
        mine.forEach { ui.prefs.addView(layoutInflater.inflate(R.layout.item_pref, ui.prefs, false).apply { (this as MaterialSwitch).text = it.label }) }
        viewModel.prefs.observe(this) { state ->
            val ready = (state as? Load.Ready)?.data
            ui.prefs.isVisible = state !is Load.Failed
            ui.prefsFailed.isVisible = state is Load.Failed
            if (state is Load.Failed) ui.prefsWhy.text = "We couldn’t load your notification choices. ${state.why}"
            ui.prefs.children.forEachIndexed { i, view ->
                view as MaterialSwitch
                view.isEnabled = ready != null
                ready ?: return@forEachIndexed
                view.setOnClickListener(null)
                view.isChecked = mine[i].read(ready)
                view.setOnClickListener { viewModel.savePrefs(mine[i].write(ready, view.isChecked)) { why -> toast(why, error = true) } }
            }
        }
    }

    override fun onResume() { super.onResume(); ui.forms.isVisible = !session.isFacilitator() }

    private fun details() = UpdateProfileRequest(ui.firstName.value.trim(), ui.lastName.value.trim(), ui.email.value.trim())

    private fun showButtons() {
        val busy = viewModel.busy.value
        ui.saveDetails.setBusy(busy == "details", if (busy == "details") "Saving" else "Save details")
        ui.savePassword.setBusy(busy == "password", if (busy == "password") "Changing" else "Change password")
        if (busy != null) return
        ui.saveDetails.isEnabled = details() != UpdateProfileRequest(session.getFirstName(), session.getLastName(), session.getEmail())
        ui.savePassword.isEnabled = ui.current.value.isNotEmpty() && ui.next.value.isNotEmpty()
    }

    private fun saveDetails() {
        val next = details()
        if (next.firstName.isEmpty()) return ui.firstName.say("Enter your first name.")
        if (next.lastName.isEmpty()) return ui.lastName.say("Enter your last name.")
        if (next.email.isEmpty()) return ui.email.say("Enter your email.")
        currentFocus?.hideKeyboard()
        viewModel.saveDetails(next) { result ->
            result.onSuccess { auth -> auth?.let(session::save); showButtons(); toast("Your details are saved") }.onFailure { ui.email.say(it.message) }
        }
    }

    private fun savePassword() {
        if (ui.next.value.length < 6) return ui.next.say("Use at least 6 characters.")
        currentFocus?.hideKeyboard()
        viewModel.savePassword(ChangePasswordRequest(ui.current.value, ui.next.value)) { result ->
            result.onSuccess { ui.current.value = ""; ui.next.value = ""; toast("Password changed") }.onFailure { ui.current.say(it.message) }
        }
    }
}
