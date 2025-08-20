package com.xiaota.lantransfer.presentation.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import com.xiaota.lantransfer.network.services.NetworkDeviceService
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NetworkViewModel(application: Application) : AndroidViewModel(application) {
    
    private val networkService = NetworkDeviceService(application)
    
    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()
    
    private val _discoveredDevices = MutableStateFlow<List<NetworkDeviceService.DeviceInfo>>(emptyList())
    val discoveredDevices: StateFlow<List<NetworkDeviceService.DeviceInfo>> = _discoveredDevices.asStateFlow()
    
    private val _searchMessage = MutableStateFlow("")
    val searchMessage: StateFlow<String> = _searchMessage.asStateFlow()
    
    fun startSearch() {
        if (_isSearching.value) return
        
        _isSearching.value = true
        _searchMessage.value = "正在搜索局域网设备..."
        _discoveredDevices.value = emptyList()
        
        networkService.startDiscovery { deviceInfo ->
            viewModelScope.launch {
                val currentDevices = _discoveredDevices.value.toMutableList()
                val existingIndex = currentDevices.indexOfFirst { it.ipAddress == deviceInfo.ipAddress }
                
                if (existingIndex >= 0) {
                    currentDevices[existingIndex] = deviceInfo
                } else {
                    currentDevices.add(deviceInfo)
                }
                
                _discoveredDevices.value = currentDevices
                _searchMessage.value = "发现 ${currentDevices.size} 个设备"
            }
        }
    }
    
    fun stopSearch() {
        _isSearching.value = false
        _searchMessage.value = ""
        networkService.stopDiscovery()
    }
    
    fun getDiscoveredDevices(): List<NetworkDeviceService.DeviceInfo> {
        return networkService.getDiscoveredDevices()
    }
    
    override fun onCleared() {
        super.onCleared()
        networkService.stopDiscovery()
    }
}
