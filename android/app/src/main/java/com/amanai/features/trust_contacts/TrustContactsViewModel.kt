package com.amanai.features.trust_contacts

import androidx.lifecycle.ViewModel
import com.amanai.data.local.PreferenceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

data class ContactData(
    val name: String = "",
    val phone: String = "",
    val isAppUser: Boolean = false,
    val fcmToken: String? = null
)

data class TrustContactsUiState(
    val contact1: ContactData = ContactData(),
    val contact2: ContactData = ContactData(),
    val contact3: ContactData = ContactData(),
    val contact2Enabled: Boolean = false,
    val contact3Enabled: Boolean = false,
    val isPairing: Boolean = false,
    val pairingMessage: String? = null
)

class TrustContactsViewModel(
    private val preferenceManager: PreferenceManager,
    private val authRepository: com.amanai.network.AuthRepository = com.amanai.network.AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrustContactsUiState())
    val uiState: StateFlow<TrustContactsUiState> = _uiState.asStateFlow()

    init {
        _uiState.update { 
            it.copy(
                contact1 = ContactData(
                    name = preferenceManager.contact1Name ?: "",
                    phone = preferenceManager.contact1Phone ?: "",
                    isAppUser = preferenceManager.contact1IsAppUser,
                    fcmToken = preferenceManager.contact1FcmToken
                ),
                contact2 = ContactData(
                    name = preferenceManager.contact2Name ?: "",
                    phone = preferenceManager.contact2Phone ?: "",
                    isAppUser = preferenceManager.contact2IsAppUser,
                    fcmToken = preferenceManager.contact2FcmToken
                ),
                contact3 = ContactData(
                    name = preferenceManager.contact3Name ?: "",
                    phone = preferenceManager.contact3Phone ?: "",
                    isAppUser = preferenceManager.contact3IsAppUser,
                    fcmToken = preferenceManager.contact3FcmToken
                ),
                contact2Enabled = preferenceManager.contact2Name != null || preferenceManager.contact2Phone != null,
                contact3Enabled = preferenceManager.contact3Name != null || preferenceManager.contact3Phone != null
            )
        }
    }

    fun updateContact1(name: String, phone: String) {
        _uiState.update { it.copy(contact1 = ContactData(name, phone)) }
    }

    fun updateContact2(name: String, phone: String) {
        _uiState.update { it.copy(contact2 = ContactData(name, phone)) }
    }

    fun updateContact3(name: String, phone: String) {
        _uiState.update { it.copy(contact3 = ContactData(name, phone)) }
    }

    fun enableContact2() {
        _uiState.update { it.copy(contact2Enabled = true) }
    }

    fun enableContact3() {
        _uiState.update { it.copy(contact3Enabled = true) }
    }

    fun saveContacts() {
        val state = _uiState.value
        preferenceManager.contact1Name = state.contact1.name
        preferenceManager.contact1Phone = state.contact1.phone
        preferenceManager.contact1IsAppUser = state.contact1.isAppUser
        preferenceManager.contact1FcmToken = state.contact1.fcmToken
        
        if (state.contact2Enabled) {
            preferenceManager.contact2Name = state.contact2.name
            preferenceManager.contact2Phone = state.contact2.phone
            preferenceManager.contact2IsAppUser = state.contact2.isAppUser
            preferenceManager.contact2FcmToken = state.contact2.fcmToken
        }
        
        if (state.contact3Enabled) {
            preferenceManager.contact3Name = state.contact3.name
            preferenceManager.contact3Phone = state.contact3.phone
            preferenceManager.contact3IsAppUser = state.contact3.isAppUser
            preferenceManager.contact3FcmToken = state.contact3.fcmToken
        }
    }

    fun pairWithContact(index: Int) {
        val contact = when(index) {
            1 -> _uiState.value.contact1
            2 -> _uiState.value.contact2
            else -> _uiState.value.contact3
        }

        if (contact.phone.isEmpty()) {
            _uiState.update { it.copy(pairingMessage = "Enter a phone number first") }
            return
        }

        _uiState.update { it.copy(isPairing = true, pairingMessage = "Searching for user...") }

        viewModelScope.launch {
            val result = authRepository.searchUser(contact.phone)
            result.onSuccess { response ->
                val updated = contact.copy(isAppUser = true, fcmToken = response.pushToken)
                _uiState.update { state ->
                    val newState = when(index) {
                        1 -> state.copy(contact1 = updated)
                        2 -> state.copy(contact2 = updated)
                        else -> state.copy(contact3 = updated)
                    }
                    newState.copy(isPairing = false, pairingMessage = "Success! Contact linked.")
                }
                saveContacts()
            }.onFailure { error ->
                _uiState.update { it.copy(
                    isPairing = false, 
                    pairingMessage = "User not found or connection error"
                ) }
            }
        }
    }

    fun clearPairingMessage() {
        _uiState.update { it.copy(pairingMessage = null) }
    }

    fun addContactFromQr(name: String, phone: String, pushToken: String?) {
        _uiState.update { state ->
            val updatedContact = ContactData(
                name = name,
                phone = phone,
                isAppUser = true,
                fcmToken = pushToken
            )
            
            when {
                state.contact1.phone.isEmpty() -> state.copy(contact1 = updatedContact)
                !state.contact2Enabled -> state.copy(contact2Enabled = true, contact2 = updatedContact)
                !state.contact3Enabled -> state.copy(contact3Enabled = true, contact3 = updatedContact)
                else -> state.copy(contact1 = updatedContact) // Overwrite first if full
            }
        }
        saveContacts()
    }
}
