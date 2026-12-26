package com.example.peertayo_mobile.ui

import androidx.activity.ComponentActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.peertayo_mobile.data.repository.EvaluationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

inline fun <reified T : ViewModel> ComponentActivity.vm(): Lazy<T> = lazy { ViewModelProvider(this)[T::class.java] }

/** Kept by the activity, so switching tabs shows the last data at once instead of loading again. */
inline fun <reified T : ViewModel> Fragment.activityVm(): Lazy<T> = lazy { ViewModelProvider(requireActivity())[T::class.java] }

sealed class Load<out T> {
    object Waiting : Load<Nothing>()
    data class Failed(val why: String) : Load<Nothing>()
    data class Ready<T>(val data: T) : Load<T>()
}

/** What came of something the person asked for: a message to show, and whether it went wrong. */
class Outcome(val message: String, val failed: Boolean = false)

/** A screen that shows one load of data from the server and can ask for it again. */
abstract class LoadViewModel<T> : ViewModel() {
    protected val repository = EvaluationRepository()
    private val _state = MutableLiveData<Load<T>>(Load.Waiting)
    val state: LiveData<Load<T>> = _state
    private val _outcome = MutableLiveData<Outcome?>()
    val outcome: LiveData<Outcome?> = _outcome
    private var job: Job? = null

    val data: T? get() = (_state.value as? Load.Ready<T>)?.data

    protected abstract suspend fun fetch(): T

    /** Data already on screen stays there while it reloads, and if that fails. */
    fun reload() {
        job?.cancel()
        if (data == null) _state.value = Load.Waiting
        job = viewModelScope.launch {
            val result = runCatching { fetch() }
            result.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
            result.onSuccess { if (it != data) _state.value = Load.Ready(it) }
                .onFailure { if (data == null) _state.value = Load.Failed(it.message ?: "Check your connection, then try again.") }
        }
    }

    /** Does one thing on the server, says how it went, then refreshes. */
    fun act(message: String, onDone: () -> Unit = {}, work: suspend EvaluationRepository.() -> Result<*>) {
        viewModelScope.launch {
            val result = repository.work()
            _outcome.value = Outcome(if (result.isSuccess) message else result.exceptionOrNull()?.message.orEmpty(), result.isFailure)
            if (result.isSuccess) { onDone(); reload() }
        }
    }

    fun outcomeShown() { _outcome.value = null }
}
