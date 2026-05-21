package com.example.a207503_attarasyaadyajomantara_cikguizwan_lab5

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.a207503_attarasyaadyajomantara_cikguizwan_lab5.data.KouleejEntity
import com.example.a207503_attarasyaadyajomantara_cikguizwan_lab5.data.KouleejRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// ─── User profile data (carried over from Lab 4 — still in-memory, not the
//     focus of Lab 5). Only the Kouleej list is persisted via Room. ───────
data class KahootUser(
    val username: String = "",
    val gradeLevel: String = "",
    val favoriteSubject: String = ""
)

/**
 * The shared ViewModel. Now backed by Room via [KouleejRepository] instead of
 * an in-memory MutableStateFlow.
 *
 * Reads: the repository returns a `Flow<List<KouleejEntity>>` which we convert
 * to `StateFlow` using `stateIn(viewModelScope, ...)` so the UI can observe a
 * value-holding cold→hot stream.
 *
 * Writes: launched via `viewModelScope` because all DAO write methods are
 * `suspend`. The UI layer doesn't need to know about coroutines.
 */
class KouleejViewModel(
    private val repository: KouleejRepository
) : ViewModel() {

    // ── Persistent: user-created Kouleejes (Room) ──────────────
    val kouleejes: StateFlow<List<KouleejEntity>> =
        repository.getAllKouleejesStream()
            .stateIn(
                scope        = viewModelScope,
                started      = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    // ── In-memory: user profile (unchanged from Lab 4) ─────────
    private val _user = MutableStateFlow(KahootUser())
    val user: StateFlow<KahootUser> = _user.asStateFlow()

    // ── In-memory: id of the kouleej selected for the Detail screen ──
    private val _selectedKouleejId = MutableStateFlow<Int?>(null)
    val selectedKouleejId: StateFlow<Int?> = _selectedKouleejId.asStateFlow()

    // ── User profile (Lab 4 API, kept exactly) ─────────────────
    fun updateUser(username: String, gradeLevel: String, favoriteSubject: String) {
        _user.value = KahootUser(
            username        = username,
            gradeLevel      = gradeLevel,
            favoriteSubject = favoriteSubject
        )
    }

    // ── Kouleej list: add / delete / select via Room ───────────
    fun addKouleej(title: String, subject: String, questionCount: Int, description: String) {
        viewModelScope.launch {
            repository.insertKouleej(
                KouleejEntity(
                    title         = title,
                    subject       = subject,
                    questionCount = questionCount,
                    description   = description
                )
            )
        }
    }

    fun deleteKouleej(id: Int) {
        viewModelScope.launch {
            // Need the entity instance to call DAO @Delete; build a stub with
            // the matching primary key (Room only looks at the @PrimaryKey).
            val target = kouleejes.value.firstOrNull { it.id == id } ?: return@launch
            repository.deleteKouleej(target)
        }
    }

    fun selectKouleej(id: Int) {
        _selectedKouleejId.value = id
    }

    companion object {
        // How long to keep the Flow active after the last subscriber leaves
        // (e.g. during a config change). 5s mirrors the Now-in-Android sample.
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
