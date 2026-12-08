package com.shieldteq.bhumi.ui.land

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shieldteq.bhumi.data.GeoCoordinate
import com.shieldteq.bhumi.data.Land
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

    private val _selectedMapLandId = MutableStateFlow<String?>(null)
    val selectedMapLandId: StateFlow<String?> = _selectedMapLandId.asStateFlow()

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
        if (_selectedMapLandId.value == id) {
            _selectedMapLandId.value = null
        }
        persist()
    }

    fun selectLandOnMap(id: String?) {
        _selectedMapLandId.value = id
    }

    private fun persist() {
        val snapshot = _lands.value
        viewModelScope.launch(Dispatchers.IO) {
            repository.save(snapshot)
        }
    }
}
