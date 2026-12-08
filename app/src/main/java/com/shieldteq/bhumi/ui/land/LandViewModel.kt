package com.shieldteq.bhumi.ui.land

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shieldteq.bhumi.data.GeoCoordinate
import com.shieldteq.bhumi.data.Land
import com.shieldteq.bhumi.data.LandApi
import com.shieldteq.bhumi.data.LandRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LandViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LandRepository(application)

    private val _lands = MutableStateFlow<List<Land>>(emptyList())
    val lands: StateFlow<List<Land>> = _lands.asStateFlow()

    private val _selectedMapLandIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedMapLandIds: StateFlow<Set<String>> = _selectedMapLandIds.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    init {
        viewModelScope.launch {
            _lands.value = withContext(Dispatchers.IO) { repository.load() }
        }
    }

    fun addLand(name: String, coordinates: List<GeoCoordinate>): Boolean {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || coordinates.size < 3) return false

        _lands.update { current ->
            current + Land(name = trimmedName, coordinates = coordinates)
        }
        persist()
        return true
    }

    fun updateLand(id: String, name: String, coordinates: List<GeoCoordinate>): Boolean {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || coordinates.size < 3) return false

        var updated = false
        _lands.update { current ->
            current.map { land ->
                if (land.id != id) {
                    land
                } else {
                    updated = true
                    land.copy(name = trimmedName, coordinates = coordinates)
                }
            }
        }
        if (updated) persist()
        return updated
    }

    fun removeLand(id: String) {
        _lands.update { current -> current.filterNot { it.id == id } }
        _selectedMapLandIds.update { it - id }
        persist()
    }

    /** Replace selection with a single land (e.g. open from lands list). */
    fun selectLandOnMap(id: String?) {
        _selectedMapLandIds.value = if (id == null) emptySet() else setOf(id)
    }

    /** Toggle a land in/out of the map selection. */
    fun toggleLandOnMap(id: String) {
        _selectedMapLandIds.update { current ->
            if (id in current) current - id else current + id
        }
    }

    fun clearMapLandSelection() {
        _selectedMapLandIds.value = emptySet()
    }

    fun syncLands(onResult: (Result<Int>) -> Unit) {
        if (_isSyncing.value) return

        viewModelScope.launch {
            _isSyncing.value = true
            val result = runCatching {
                val remoteLands = withContext(Dispatchers.IO) { LandApi.fetchLands() }
                val remoteIds = remoteLands.map { it.id }.toSet()
                _lands.value = remoteLands
                _selectedMapLandIds.update { it.intersect(remoteIds) }
                persist()
                remoteLands.size
            }
            _isSyncing.value = false
            onResult(result)
        }
    }

    private fun persist() {
        val snapshot = _lands.value
        viewModelScope.launch(Dispatchers.IO) {
            repository.save(snapshot)
        }
    }
}
