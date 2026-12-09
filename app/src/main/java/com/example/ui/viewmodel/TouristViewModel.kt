package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HalabjaTouristCatalog
import com.example.data.remote.AdminEditablePlace
import com.example.data.remote.FirestoreTouristRepository
import com.example.model.EditableRegion
import com.example.model.EmailRoleInvite
import com.example.model.PlaceUserState
import com.example.model.StaffRole
import com.example.model.TouristPlace
import com.example.model.TouristRegion
import com.example.model.UserAccountRecord
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TouristTab {
    PLACES,
    MAP,
    SAVED,
    GUIDE,
    ADMIN
}

data class TouristUiState(
    val activeTab: TouristTab = TouristTab.PLACES,
    val searchQuery: String = "",
    val selectedRegion: TouristRegion? = null,
    val selectedPlace: TouristPlace? = null,
    val allPlaces: List<TouristPlace> = HalabjaTouristCatalog.allPlaces,
    val publishedRegions: List<EditableRegion> = FirestoreTouristRepository.defaultEditableRegions(),
    val userStates: Map<String, PlaceUserState> = emptyMap(),
    val adminPlaces: List<AdminEditablePlace> = emptyList(),
    val staffRegions: List<EditableRegion> = FirestoreTouristRepository.defaultEditableRegions(),
    val userAccounts: List<UserAccountRecord> = emptyList(),
    val emailRoleInvites: List<EmailRoleInvite> = emptyList(),
    val isAdmin: Boolean = false,
    val isHelper: Boolean = false,
    val isAdminMutating: Boolean = false,
    val adminStatusMessage: String? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val isStaff: Boolean
        get() = isAdmin || isHelper

    val featuredPlaces: List<TouristPlace>
        get() = allPlaces.filter { it.isFeatured }

    fun regionTitle(region: TouristRegion): String =
        publishedRegions.firstOrNull { it.region == region }?.titleKu
            ?: staffRegions.firstOrNull { it.region == region }?.titleKu
            ?: region.titleKu

    val filteredPlaces: List<TouristPlace>
        get() {
            val q = searchQuery.trim()
            return allPlaces.filter { place ->
                val matchesRegion = selectedRegion == null || place.region == selectedRegion
                val regionLabel = regionTitle(place.region)
                val matchesQuery = q.isEmpty() ||
                    place.nameKu.contains(q, ignoreCase = true) ||
                    place.subtitleKu.contains(q, ignoreCase = true) ||
                    regionLabel.contains(q, ignoreCase = true) ||
                    place.descriptionKu.contains(q, ignoreCase = true)
                matchesRegion && matchesQuery
            }
        }

    val favoritePlaces: List<TouristPlace>
        get() = allPlaces.filter { userStates[it.id]?.isFavorite == true }

    val visitedPlaces: List<TouristPlace>
        get() = allPlaces.filter { userStates[it.id]?.isVisited == true }
}

private sealed interface SyncResult<out T> {
    data class Success<T>(val data: T) : SyncResult<T>
    data class Error(val message: String) : SyncResult<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class TouristViewModel(
    private val repository: FirestoreTouristRepository,
    private val currentUserId: String,
    private val isBootstrappedAdmin: Boolean = false,
    currentUser: FirebaseUser? = null
) : ViewModel() {

    private val _navState = MutableStateFlow(TouristUiState(isAdmin = isBootstrappedAdmin))
    private val _mutationError = MutableStateFlow<String?>(null)
    private val _adminMutating = MutableStateFlow(false)
    private val _adminStatus = MutableStateFlow<String?>(null)
    private var hasAutoSeededStaff = false

    init {
        if (currentUser != null) {
            viewModelScope.launch {
                repository.syncCurrentUserAccount(currentUser).onFailure { err ->
                    _mutationError.value = err.localizedMessage ?: "نەتوانرا زانیاری هەژمار تۆمار بکرێت"
                }
            }
        }
    }

    private val isPromotedAdminStream = if (isBootstrappedAdmin) {
        flowOf(false)
    } else {
        repository.observeIsAdmin(currentUserId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    private val isAdminStream = isPromotedAdminStream.map { promoted -> isBootstrappedAdmin || promoted }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = isBootstrappedAdmin
        )

    private val isHelperStream = if (isBootstrappedAdmin) {
        flowOf(false)
    } else {
        repository.observeIsHelper(currentUserId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    private val isStaffStream = combine(isAdminStream, isHelperStream) { admin, helper -> admin || helper }

    private val placesStream = repository.observePublishedPlaces()
        .map<List<TouristPlace>, SyncResult<List<TouristPlace>>> { SyncResult.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing tourist places", rootError)
            emit(SyncResult.Error(rootError.localizedMessage ?: "کێشە لە هێنانی شوێنەکان"))
        }

    private val publishedRegionsStream = repository.observePublishedRegions()
        .map<List<EditableRegion>, SyncResult<List<EditableRegion>>> { SyncResult.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(SyncResult.Success(FirestoreTouristRepository.defaultEditableRegions()))
        }

    private val userStatesStream = repository.observeUserStates(currentUserId)
        .map<Map<String, PlaceUserState>, SyncResult<Map<String, PlaceUserState>>> { SyncResult.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user place states", rootError)
            emit(SyncResult.Error(rootError.localizedMessage ?: "کێشە لە هێنانی دڵخوازەکان"))
        }

    private val staffPlacesStream = isStaffStream.flatMapLatest { staff ->
        if (!staff) {
            flowOf(SyncResult.Success(emptyList()))
        } else {
            repository.observeAllStaffPlaces()
                .onEach { list ->
                    if (list.isEmpty() && !hasAutoSeededStaff) {
                        hasAutoSeededStaff = true
                        seedDefaultPlaces(overwriteExisting = false)
                    }
                }
                .map<List<AdminEditablePlace>, SyncResult<List<AdminEditablePlace>>> { SyncResult.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing staff places", rootError)
                    emit(SyncResult.Error(rootError.localizedMessage ?: "کێشە لە هێنانی لیستی بەڕێوەبردن"))
                }
        }
    }

    private val staffRegionsStream = isStaffStream.flatMapLatest { staff ->
        if (!staff) {
            flowOf(SyncResult.Success(FirestoreTouristRepository.defaultEditableRegions()))
        } else {
            repository.observeAllStaffRegions()
                .map<List<EditableRegion>, SyncResult<List<EditableRegion>>> { SyncResult.Success(it) }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(SyncResult.Success(FirestoreTouristRepository.defaultEditableRegions()))
                }
        }
    }

    private val userAccountsStream = isAdminStream.flatMapLatest { admin ->
        if (!admin) {
            flowOf(SyncResult.Success(emptyList()))
        } else {
            repository.observeUserAccounts()
                .map<List<UserAccountRecord>, SyncResult<List<UserAccountRecord>>> { SyncResult.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing user accounts", rootError)
                    emit(SyncResult.Error(rootError.localizedMessage ?: "کێشە لە هێنانی بەکارهێنەران"))
                }
        }
    }

    private val emailRoleInvitesStream = isAdminStream.flatMapLatest { admin ->
        if (!admin) {
            flowOf(SyncResult.Success(emptyList()))
        } else {
            repository.observeEmailRoleInvites()
                .map<List<EmailRoleInvite>, SyncResult<List<EmailRoleInvite>>> { SyncResult.Success(it) }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(SyncResult.Success(emptyList()))
                }
        }
    }

    private val adminControls = combine(_adminMutating, _adminStatus) { busy, msg -> busy to msg }

    private val adminRolesBundle = combine(
        isAdminStream,
        isHelperStream,
        userAccountsStream,
        emailRoleInvitesStream
    ) { admin, helper, accounts, invites ->
        Quad(admin, helper, accounts, invites)
    }

    private val staffDataBundle = combine(
        staffPlacesStream,
        staffRegionsStream,
        adminRolesBundle
    ) { places, regions, roles ->
        Triple(places, regions, roles)
    }

    private val publicDataBundle = combine(
        placesStream,
        publishedRegionsStream,
        userStatesStream,
        _mutationError
    ) { places, regions, states, mutErr ->
        Quad(places, regions, states, mutErr)
    }

    val uiState: StateFlow<TouristUiState> = combine(
        _navState,
        publicDataBundle,
        staffDataBundle,
        adminControls
    ) { nav, pub, staff, controls ->
        val (placesRes, pubRegionsRes, statesRes, mutationErr) = pub
        val (staffPlacesRes, staffRegionsRes, rolesBundle) = staff
        val (isAdmin, isHelper, accountsRes, invitesRes) = rolesBundle
        val isStaff = isAdmin || isHelper

        val places = (placesRes as? SyncResult.Success)?.data ?: nav.allPlaces
        val pubRegions = (pubRegionsRes as? SyncResult.Success)?.data ?: nav.publishedRegions
        val states = (statesRes as? SyncResult.Success)?.data ?: nav.userStates
        val adminPlaces = (staffPlacesRes as? SyncResult.Success)?.data ?: nav.adminPlaces
        val staffRegions = (staffRegionsRes as? SyncResult.Success)?.data ?: nav.staffRegions
        val userAccounts = if (isAdmin) {
            (accountsRes as? SyncResult.Success)?.data ?: nav.userAccounts
        } else {
            emptyList()
        }
        val emailRoleInvites = if (isAdmin) {
            (invitesRes as? SyncResult.Success)?.data ?: nav.emailRoleInvites
        } else {
            emptyList()
        }

        val updatedSelected = nav.selectedPlace?.let { selected ->
            if (placesRes is SyncResult.Success) {
                places.firstOrNull { it.id == selected.id }
            } else {
                selected
            }
        }

        val safeTab = if (nav.activeTab == TouristTab.ADMIN && !isStaff) TouristTab.PLACES else nav.activeTab

        val errMsg = mutationErr
            ?: (placesRes as? SyncResult.Error)?.message
            ?: (statesRes as? SyncResult.Error)?.message
            ?: (if (isStaff) (staffPlacesRes as? SyncResult.Error)?.message else null)
            ?: (if (isAdmin) (accountsRes as? SyncResult.Error)?.message else null)

        nav.copy(
            activeTab = safeTab,
            allPlaces = places,
            publishedRegions = pubRegions,
            userStates = states,
            adminPlaces = if (isStaff) adminPlaces else emptyList(),
            staffRegions = if (isStaff) staffRegions else nav.staffRegions,
            userAccounts = userAccounts,
            emailRoleInvites = emailRoleInvites,
            isAdmin = isAdmin,
            isHelper = isHelper,
            isAdminMutating = controls.first,
            adminStatusMessage = controls.second,
            selectedPlace = updatedSelected,
            isLoading = false,
            errorMessage = errMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TouristUiState(isAdmin = isBootstrappedAdmin)
    )

    private fun hasAdminAccess(): Boolean = isAdminStream.value

    private fun hasStaffAccess(): Boolean = hasAdminAccess() || isHelperStream.value

    fun selectTab(tab: TouristTab) {
        val safeTab = if (tab == TouristTab.ADMIN && !hasStaffAccess()) TouristTab.PLACES else tab
        _navState.update { it.copy(activeTab = safeTab, selectedPlace = null) }
    }

    fun updateSearchQuery(query: String) {
        _navState.update { it.copy(searchQuery = query) }
    }

    fun selectRegion(region: TouristRegion?) {
        _navState.update { it.copy(selectedRegion = region) }
    }

    fun openPlaceDetail(place: TouristPlace) {
        _navState.update { it.copy(selectedPlace = place) }
    }

    fun closePlaceDetail() {
        _navState.update { it.copy(selectedPlace = null) }
    }

    fun clearError() {
        _mutationError.value = null
        _adminStatus.value = null
    }

    fun toggleFavorite(placeId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(currentUserId, placeId).onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "نەتوانرا دڵخواز بگۆڕدرێت"
            }
        }
    }

    fun toggleVisited(placeId: String) {
        viewModelScope.launch {
            repository.toggleVisited(currentUserId, placeId).onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "نەتوانرا تۆمار بکرێت"
            }
        }
    }

    fun savePersonalNote(placeId: String, note: String) {
        viewModelScope.launch {
            repository.savePersonalNote(currentUserId, placeId, note).onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "نەتوانرا یادداشت پاشەکەوت بکرێت"
            }
        }
    }

    fun seedDefaultPlaces(overwriteExisting: Boolean = false) {
        if (!hasStaffAccess()) return
        viewModelScope.launch {
            _adminMutating.value = true
            clearError()
            repository.seedDefaultPlaces(overwriteExisting).fold(
                onSuccess = { count ->
                    _adminStatus.value = if (count > 0) {
                        "$count شوێنی بنەڕەتی نێردرا بۆ فایەربەیس"
                    } else {
                        "هەموو ٣١ شوێنەکە پێشتر لە فایەربەیسدا هەن"
                    }
                },
                onFailure = { err ->
                    _mutationError.value = err.localizedMessage ?: "ناردنی شوێنەکان سەرکەوتوو نەبوو"
                }
            )
            _adminMutating.value = false
        }
    }

    fun saveAdminPlace(place: AdminEditablePlace, onSaved: () -> Unit) {
        if (!hasStaffAccess()) return
        viewModelScope.launch {
            _adminMutating.value = true
            clearError()
            repository.saveAdminPlace(place).fold(
                onSuccess = {
                    _adminStatus.value = "«${place.nameKu}» پاشەکەوت کرا و لە ئەندرۆید و ئایفۆندا نوێ بووەوە"
                    onSaved()
                },
                onFailure = { err ->
                    _mutationError.value = err.localizedMessage ?: "پاشەکەوتکردن سەرکەوتوو نەبوو"
                }
            )
            _adminMutating.value = false
        }
    }

    fun toggleAdminPublished(place: AdminEditablePlace) {
        if (!hasStaffAccess()) return
        viewModelScope.launch {
            _adminMutating.value = true
            clearError()
            val next = !place.published
            repository.togglePlacePublished(place.id, next).fold(
                onSuccess = {
                    _adminStatus.value = if (next) "«${place.nameKu}» بڵاوکرایەوە" else "«${place.nameKu}» شاردرایەوە"
                },
                onFailure = { err ->
                    _mutationError.value = err.localizedMessage ?: "گۆڕینی دۆخ سەرکەوتوو نەبوو"
                }
            )
            _adminMutating.value = false
        }
    }

    fun toggleAdminFeatured(place: AdminEditablePlace) {
        if (!hasStaffAccess()) return
        viewModelScope.launch {
            _adminMutating.value = true
            clearError()
            val next = !place.featured
            repository.togglePlaceFeatured(place.id, next).fold(
                onSuccess = {
                    _adminStatus.value = if (next) "«${place.nameKu}» هەڵبژێردرا" else "«${place.nameKu}» لە هەڵبژێردراو لابرا"
                },
                onFailure = { err ->
                    _mutationError.value = err.localizedMessage ?: "نوێکردنەوە سەرکەوتوو نەبوو"
                }
            )
            _adminMutating.value = false
        }
    }

    fun deleteAdminPlace(place: AdminEditablePlace, onDeleted: () -> Unit) {
        if (!hasStaffAccess()) return
        viewModelScope.launch {
            _adminMutating.value = true
            clearError()
            repository.deleteAdminPlace(place.id).fold(
                onSuccess = {
                    _adminStatus.value = "«${place.nameKu}» سڕایەوە"
                    onDeleted()
                },
                onFailure = { err ->
                    _mutationError.value = err.localizedMessage ?: "سڕینەوە سەرکەوتوو نەبوو"
                }
            )
            _adminMutating.value = false
        }
    }

    fun saveRegion(region: EditableRegion, onSaved: () -> Unit) {
        if (!hasStaffAccess()) return
        viewModelScope.launch {
            _adminMutating.value = true
            clearError()
            repository.saveRegion(region).fold(
                onSuccess = {
                    _adminStatus.value = "بەشی «${region.titleKu}» نوێ کرایەوە"
                    onSaved()
                },
                onFailure = { err ->
                    _mutationError.value = err.localizedMessage ?: "پاشەکەوتکردنی بەش سەرکەوتوو نەبوو"
                }
            )
            _adminMutating.value = false
        }
    }

    fun setUserRole(account: UserAccountRecord, newRole: StaffRole) {
        if (!hasAdminAccess()) return
        viewModelScope.launch {
            _adminMutating.value = true
            clearError()
            repository.setUserRole(account.uid, account.email, newRole).fold(
                onSuccess = {
                    _adminStatus.value = "ڕۆڵی «${account.email}» گۆڕدرا بۆ ${newRole.labelKu}"
                },
                onFailure = { err ->
                    _mutationError.value = err.localizedMessage ?: "گۆڕینی ڕۆڵ سەرکەوتوو نەبوو"
                }
            )
            _adminMutating.value = false
        }
    }

    fun assignRoleByEmail(email: String, role: StaffRole, onDone: () -> Unit) {
        if (!hasAdminAccess()) return
        viewModelScope.launch {
            _adminMutating.value = true
            clearError()
            repository.assignRoleByEmail(email, role).fold(
                onSuccess = {
                    _adminStatus.value = "ڕۆڵی ${role.labelKu} درا بە «${email.trim().lowercase()}»"
                    onDone()
                },
                onFailure = { err ->
                    _mutationError.value = err.localizedMessage ?: "پێدانی ڕۆڵ سەرکەوتوو نەبوو"
                }
            )
            _adminMutating.value = false
        }
    }

    fun removeEmailRoleInvite(emailKey: String) {
        if (!hasAdminAccess()) return
        viewModelScope.launch {
            _adminMutating.value = true
            clearError()
            repository.removeEmailRoleInvite(emailKey).fold(
                onSuccess = {
                    _adminStatus.value = "ڕۆڵی پێشوەختە بۆ «$emailKey» لابرا"
                },
                onFailure = { err ->
                    _mutationError.value = err.localizedMessage ?: "لابردنی ڕۆڵ سەرکەوتوو نەبوو"
                }
            )
            _adminMutating.value = false
        }
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    private companion object {
        const val TAG = "TouristVM"
    }
}
