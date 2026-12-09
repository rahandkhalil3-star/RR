package com.example.data.remote

import com.example.data.HalabjaTouristCatalog
import com.example.model.EditableRegion
import com.example.model.EmailRoleInvite
import com.example.model.PlaceUserState
import com.example.model.StaffRole
import com.example.model.TouristPlace
import com.example.model.TouristRegion
import com.example.model.UserAccountRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreTouristRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("پێویستە بە هەژماری گووگڵ بچیتە ژوورەوە.")
    }

    suspend fun syncCurrentUserAccount(user: FirebaseUser): Result<Unit> {
        val docPath = "user_accounts/${user.uid}"
        return try {
            val docRef = db.collection("user_accounts").document(user.uid)
            val snap = docRef.get().await()
            val providerId = user.providerData
                .firstOrNull { it.providerId != "firebase" }
                ?.providerId
                ?.let {
                    when {
                        it.contains("google") -> "google"
                        it.contains("apple") -> "apple"
                        it.contains("facebook") -> "facebook"
                        else -> it.take(60)
                    }
                } ?: "google"

            val safeEmail = (user.email ?: "").trim().lowercase().take(200)
            val safeName = (user.displayName ?: "").trim().take(120)

            var inviteRole: String? = null
            var inviteAddedBy = "admin"
            if (user.isEmailVerified && safeEmail.isNotBlank()) {
                try {
                    val inviteSnap = db.collection("email_roles").document(safeEmail).get().await()
                    if (inviteSnap.exists()) {
                        val candidate = inviteSnap.getString("role")?.uppercase()
                        if (candidate == "HELPER" || candidate == "ADMIN") {
                            inviteRole = candidate
                            inviteAddedBy = inviteSnap.getString("addedBy")?.takeIf { it.isNotBlank() } ?: "admin"
                        }
                    }
                } catch (_: Exception) {
                    // Ignore if no invite or unreadable
                }
            }

            val resolvedRole: String
            if (!snap.exists()) {
                resolvedRole = when {
                    isAuthorizedAdmin(user) -> "ADMIN"
                    inviteRole != null -> inviteRole
                    else -> "MEMBER"
                }
                docRef.set(
                    mapOf(
                        "email" to safeEmail,
                        "displayName" to safeName,
                        "provider" to providerId,
                        "role" to resolvedRole,
                        "lastLoginAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingRole = snap.getString("role")?.uppercase() ?: "MEMBER"
                resolvedRole = when {
                    isAuthorizedAdmin(user) -> "ADMIN"
                    inviteRole != null -> inviteRole
                    else -> existingRole
                }
                val updates = mutableMapOf<String, Any>(
                    "email" to safeEmail,
                    "displayName" to safeName,
                    "provider" to providerId,
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (resolvedRole != existingRole) {
                    updates["role"] = resolvedRole
                }
                docRef.update(updates).await()
            }

            if (!isAuthorizedAdmin(user) && safeEmail.isNotBlank()) {
                when (resolvedRole) {
                    "HELPER" -> {
                        val helperRef = db.collection("helpers").document(user.uid)
                        if (!helperRef.get().await().exists()) {
                            helperRef.set(
                                mapOf(
                                    "email" to safeEmail,
                                    "addedBy" to inviteAddedBy,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                    "ADMIN" -> {
                        val adminRef = db.collection("admins").document(user.uid)
                        if (!adminRef.get().await().exists()) {
                            adminRef.set(
                                mapOf(
                                    "email" to safeEmail,
                                    "addedBy" to inviteAddedBy,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeIsHelper(userId: String): Flow<Boolean> =
        db.collection("helpers").document(userId)
            .snapshots()
            .map { snapshot -> snapshot.exists() }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(false)
            }

    fun observeIsAdmin(userId: String): Flow<Boolean> =
        db.collection("admins").document(userId)
            .snapshots()
            .map { snapshot -> snapshot.exists() }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(false)
            }

    fun observePublishedPlaces(): Flow<List<TouristPlace>> = flow {
        requireUserId()
        val path = "tourist_places"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    val remoteEnriched = snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                FirestoreTouristPlace::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .sortedBy { it.sortOrder }
                        .map { HalabjaTouristCatalog.enrichWithBundledGallery(it.toDomain()) }

                    if (remoteEnriched.isEmpty()) {
                        HalabjaTouristCatalog.allPlaces
                    } else {
                        val existingIds = remoteEnriched.map { it.id }.toSet()
                        val newDefaults = HalabjaTouristCatalog.allPlaces.filter { it.id !in existingIds }
                        remoteEnriched + newDefaults
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublishedRegions(): Flow<List<EditableRegion>> = flow {
        requireUserId()
        val path = "tourist_regions"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.isEmpty) {
                        defaultEditableRegions()
                    } else {
                        val docsById = snapshot.documents.mapNotNull { doc ->
                            val regionEnum = enumValues<TouristRegion>().firstOrNull { it.name == doc.id }
                                ?: return@mapNotNull null
                            val parsed = doc.toObject(
                                FirestoreTouristRegion::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            parsed?.toDomain(regionEnum)
                        }
                        docsById.sortedBy { it.sortOrder }
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(defaultEditableRegions())
                }
        )
    }

    fun observeAllStaffRegions(): Flow<List<EditableRegion>> = flow {
        requireStaff()
        val path = "tourist_regions"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    val remoteByRegion = snapshot.documents.mapNotNull { doc ->
                        val regionEnum = enumValues<TouristRegion>().firstOrNull { it.name == doc.id }
                            ?: return@mapNotNull null
                        val parsed = doc.toObject(
                            FirestoreTouristRegion::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        regionEnum to parsed?.toDomain(regionEnum)
                    }.toMap()

                    TouristRegion.entries.map { regionEnum ->
                        remoteByRegion[regionEnum] ?: EditableRegion(region = regionEnum)
                    }.sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun seedDefaultRegions(overwriteExisting: Boolean = false): Result<Int> {
        var docPath = "tourist_regions"
        return try {
            val uid = requireStaff()
            var count = 0
            for (region in TouristRegion.entries) {
                val docRef = db.collection("tourist_regions").document(region.name)
                docPath = docRef.path
                val snap = docRef.get().await()
                if (!snap.exists()) {
                    docRef.set(
                        mapOf(
                            "titleKu" to region.titleKu,
                            "published" to true,
                            "sortOrder" to region.defaultSortOrder,
                            "updatedBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    count++
                } else if (overwriteExisting) {
                    docRef.update(
                        mapOf(
                            "titleKu" to region.titleKu,
                            "published" to true,
                            "sortOrder" to region.defaultSortOrder,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    count++
                }
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveRegion(item: EditableRegion): Result<Unit> {
        val docPath = "tourist_regions/${item.region.name}"
        return try {
            val uid = requireStaff()
            val cleanTitle = item.titleKu.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "ناوی بەش نابێت بەتاڵ بێت." }
            // Ensure all 7 regions exist in Firestore so hiding one works cleanly across devices
            seedDefaultRegions(overwriteExisting = false)

            val docRef = db.collection("tourist_regions").document(item.region.name)
            val snap = docRef.get().await()
            val payload = mapOf(
                "titleKu" to cleanTitle,
                "published" to item.published,
                "sortOrder" to item.sortOrder.coerceIn(0, 1000),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                docRef.set(payload + mapOf("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserStates(userId: String): Flow<Map<String, PlaceUserState>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/place_states"
        emitAll(
            db.collection("users").document(uid).collection("place_states")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                FirestorePlaceUserState::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .associate { it.id to it.toDomain() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleFavorite(userId: String, placeId: String): Result<Unit> =
        mutateUserState(userId, placeId) { existing ->
            val currentFav = existing?.favorite ?: false
            if (existing == null) {
                CreateOrUpdate.Create(
                    mapOf(
                        "favorite" to true,
                        "visited" to false,
                        "personalNote" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                CreateOrUpdate.Update(
                    mapOf(
                        "favorite" to !currentFav,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

    suspend fun toggleVisited(userId: String, placeId: String): Result<Unit> =
        mutateUserState(userId, placeId) { existing ->
            val currentVisited = existing?.visited ?: false
            if (existing == null) {
                CreateOrUpdate.Create(
                    mapOf(
                        "favorite" to false,
                        "visited" to true,
                        "personalNote" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                CreateOrUpdate.Update(
                    mapOf(
                        "visited" to !currentVisited,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

    suspend fun savePersonalNote(userId: String, placeId: String, note: String): Result<Unit> {
        val trimmed = note.take(1000)
        return mutateUserState(userId, placeId) { existing ->
            if (existing == null) {
                CreateOrUpdate.Create(
                    mapOf(
                        "favorite" to false,
                        "visited" to false,
                        "personalNote" to trimmed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                CreateOrUpdate.Update(
                    mapOf(
                        "personalNote" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
    }

    private sealed interface CreateOrUpdate {
        data class Create(val data: Map<String, Any>) : CreateOrUpdate
        data class Update(val data: Map<String, Any>) : CreateOrUpdate
    }

    private suspend fun mutateUserState(
        userId: String,
        placeId: String,
        buildMutation: (FirestorePlaceUserState?) -> CreateOrUpdate
    ): Result<Unit> {
        var docPath = "users/$userId/place_states/$placeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(placeId.isNotBlank()) { "Place ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("place_states").document(placeId)
            docPath = docRef.path

            val snap = docRef.get().await()
            val existing = if (snap.exists()) {
                snap.toObject(
                    FirestorePlaceUserState::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            when (val mutation = buildMutation(existing)) {
                is CreateOrUpdate.Create -> docRef.set(mutation.data).await()
                is CreateOrUpdate.Update -> docRef.update(mutation.data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllStaffPlaces(): Flow<List<AdminEditablePlace>> = flow {
        requireStaff()
        val path = "tourist_places"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                FirestoreTouristPlace::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .sortedBy { it.sortOrder }
                        .map { it.toEditableAdminPlace() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserAccounts(): Flow<List<UserAccountRecord>> = flow {
        requireAdmin()
        val path = "user_accounts"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                FirestoreUserAccount::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .map { it.toDomain() }
                        .sortedWith(
                            compareBy<UserAccountRecord> { it.role.ordinal }
                                .thenByDescending { it.lastLoginMillis }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeEmailRoleInvites(): Flow<List<EmailRoleInvite>> = flow {
        requireAdmin()
        val path = "email_roles"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc ->
                            doc.toObject(
                                FirestoreEmailRoleInvite::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .map { it.toDomain() }
                        .sortedBy { it.email }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun setUserRole(
        targetUid: String,
        targetEmail: String,
        newRole: StaffRole
    ): Result<Unit> {
        val docPath = "user_accounts/$targetUid"
        return try {
            val adminUid = requireAdmin()
            require(VALID_ID_REGEX.matches(targetUid)) { "ناسنامەی بەکارهێنەر نادروستە." }
            val normalizedEmail = targetEmail.trim().lowercase()
            require(!isBootstrappedAdminEmail(normalizedEmail)) {
                "ناکرێت ڕۆڵی ئەدمینی سەرەکی بگۆڕدرێت."
            }

            val batch = db.batch()
            val accountRef = db.collection("user_accounts").document(targetUid)
            val helperRef = db.collection("helpers").document(targetUid)
            val adminRef = db.collection("admins").document(targetUid)

            batch.update(
                accountRef,
                mapOf(
                    "role" to newRole.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val safeEmail = normalizedEmail.take(200).ifEmpty { "staff@halabja.app" }
            when (newRole) {
                StaffRole.MEMBER -> {
                    batch.delete(helperRef)
                    batch.delete(adminRef)
                }
                StaffRole.HELPER -> {
                    batch.set(
                        helperRef,
                        mapOf(
                            "email" to safeEmail,
                            "addedBy" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.delete(adminRef)
                }
                StaffRole.ADMIN -> {
                    batch.set(
                        adminRef,
                        mapOf(
                            "email" to safeEmail,
                            "addedBy" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.delete(helperRef)
                }
            }
            if (normalizedEmail.length >= 3) {
                batch.delete(db.collection("email_roles").document(normalizedEmail))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun assignRoleByEmail(rawEmail: String, role: StaffRole): Result<Unit> {
        val email = rawEmail.trim().lowercase()
        val docPath = "email_roles/$email"
        return try {
            val adminUid = requireAdmin()
            require(email.length in 5..200 && email.contains("@") && email.contains(".")) {
                "تکایە ناونیشانی جیمەیڵێکی دروست بنووسە."
            }
            require(!isBootstrappedAdminEmail(email)) {
                "ئەم جیمەیڵە پێشتر ئەدمینی سەرەکییە."
            }

            val existingSnap = db.collection("user_accounts")
                .whereEqualTo("email", email)
                .get()
                .await()
            val matchedDoc = existingSnap.documents.firstOrNull()
            if (matchedDoc != null) {
                return setUserRole(matchedDoc.id, email, role)
            }

            if (role == StaffRole.MEMBER) {
                db.collection("email_roles").document(email).delete().await()
            } else {
                val inviteRef = db.collection("email_roles").document(email)
                val snap = inviteRef.get().await()
                if (!snap.exists()) {
                    inviteRef.set(
                        mapOf(
                            "email" to email,
                            "role" to role.name,
                            "addedBy" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    inviteRef.update(
                        mapOf(
                            "role" to role.name,
                            "addedBy" to adminUid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeEmailRoleInvite(emailKey: String): Result<Unit> {
        val cleanKey = emailKey.trim().lowercase()
        val docPath = "email_roles/$cleanKey"
        return try {
            requireAdmin()
            require(cleanKey.length in 3..200) { "ئیمەیڵ نادروستە." }
            db.collection("email_roles").document(cleanKey).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultPlaces(overwriteExisting: Boolean = false): Result<Int> {
        var currentPath = "tourist_places"
        return try {
            val uid = requireStaff()
            var count = 0
            HalabjaTouristCatalog.allPlaces.forEachIndexed { index, place ->
                val item = AdminEditablePlace(
                    id = place.id,
                    nameKu = place.nameKu,
                    subtitleKu = place.subtitleKu,
                    region = place.region,
                    category = place.category,
                    bestSeasonKu = place.bestSeasonKu,
                    distanceFromCenterKu = place.distanceFromCenterKu,
                    latitude = place.latitude,
                    longitude = place.longitude,
                    featured = place.isFeatured,
                    published = true,
                    descriptionKu = place.descriptionKu,
                    guideOverviewKu = place.guideOverviewKu,
                    highlightsKu = place.highlightsKu,
                    visitorTipsKu = place.visitorTipsKu,
                    bannerKey = FirestoreTouristPlace.bannerKeyFromRes(place.bannerRes),
                    sortOrder = (index + 1).toLong()
                )
                val docRef = db.collection("tourist_places").document(item.id)
                currentPath = docRef.path
                val snap = docRef.get().await()
                if (!snap.exists()) {
                    docRef.set(buildAdminMutablePayload(item, uid) + mapOf("createdAt" to FieldValue.serverTimestamp())).await()
                    count++
                } else if (overwriteExisting) {
                    docRef.update(buildAdminMutablePayload(item, uid)).await()
                    count++
                }
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun saveAdminPlace(item: AdminEditablePlace): Result<Unit> {
        val cleanId = item.id.trim()
        var docPath = "tourist_places/$cleanId"
        return try {
            val uid = requireStaff()
            require(VALID_ID_REGEX.matches(cleanId)) {
                "ناسنامە (ID) دەبێت تەنها پیتی ئینگلیزی، ژمارە، (-) یان (_) بێت."
            }
            validateAdminPlace(item)
            val docRef = db.collection("tourist_places").document(cleanId)
            docPath = docRef.path
            val snap = docRef.get().await()
            val payload = buildAdminMutablePayload(item.copy(id = cleanId), uid)
            if (!snap.exists()) {
                docRef.set(payload + mapOf("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePlacePublished(placeId: String, published: Boolean): Result<Unit> {
        val docPath = "tourist_places/$placeId"
        return try {
            val uid = requireStaff()
            db.collection("tourist_places").document(placeId)
                .update(
                    mapOf(
                        "published" to published,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePlaceFeatured(placeId: String, featured: Boolean): Result<Unit> {
        val docPath = "tourist_places/$placeId"
        return try {
            val uid = requireStaff()
            db.collection("tourist_places").document(placeId)
                .update(
                    mapOf(
                        "featured" to featured,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminPlace(placeId: String): Result<Unit> {
        val docPath = "tourist_places/$placeId"
        return try {
            requireStaff()
            require(VALID_ID_REGEX.matches(placeId)) { "Invalid place ID" }
            db.collection("tourist_places").document(placeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun requireAdmin(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("پێویستە بچیتە ژوورەوە.")
        if (isAuthorizedAdmin(user)) return user.uid
        val isPromotedAdmin = db.collection("admins").document(user.uid).get().await().exists()
        check(isPromotedAdmin) { "تەنها ئەدمین دەسەڵاتی بەڕێوەبردنی هەژمارەکانی هەیە." }
        return user.uid
    }

    private suspend fun requireStaff(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("پێویستە بچیتە ژوورەوە.")
        if (isAuthorizedAdmin(user)) return user.uid
        if (db.collection("admins").document(user.uid).get().await().exists()) return user.uid
        val isHelper = db.collection("helpers").document(user.uid).get().await().exists()
        check(isHelper) { "تەنها ئەدمین یان هێڵپەر دەسەڵاتی گۆڕانکاریی هەیە." }
        return user.uid
    }

    private fun validateAdminPlace(place: AdminEditablePlace) {
        require(place.nameKu.trim().length in 1..120) { "ناوی شوێن دەبێت ١ تا ١٢٠ پیت بێت." }
        require(place.subtitleKu.trim().length in 1..200) { "ژێرناونیشان دەبێت ١ تا ٢٠٠ پیت بێت." }
        require(place.bestSeasonKu.trim().length in 1..100) { "باشترین وەرز بنووسە." }
        require(place.distanceFromCenterKu.trim().length in 1..100) { "دووری لە سەنتەر بنووسە." }
        require(place.latitude in -90.0..90.0) { "هێڵی پانی نادروستە." }
        require(place.longitude in -180.0..180.0) { "هێڵی درێژی نادروستە." }
        require(place.descriptionKu.trim().length in 1..2000) { "وەسفی شوێن دەبێت ١ تا ٢٠٠٠ پیت بێت." }
        require(place.guideOverviewKu.trim().length in 1..1000) { "کورتەی ڕێبەر دەبێت ١ تا ١٠٠٠ پیت بێت." }
        require(place.visitorTipsKu.trim().length in 1..1000) { "ڕێنمایی گەشتیاران دەبێت ١ تا ١٠٠٠ پیت بێت." }
        require(place.sortOrder in 0L..10000L) { "ڕیزبەندی دەبێت لە نێوان ٠ بۆ ١٠٠٠٠ بێت." }
        val base64Len = place.customImageBase64?.length ?: 0
        require(base64Len <= 550_000) { "قەبارەی وێنەکە زۆر گەورەیە، تکایە وێنەیەکی تر هەڵبژێرە." }
        val url = place.customImageUrl?.trim().orEmpty()
        if (url.isNotEmpty()) {
            require(url.startsWith("https://") && url.length <= 1000) {
                "بەستەری وێنە دەبێت بە https:// دەست پێ بکات."
            }
        }
    }

    private fun buildAdminMutablePayload(place: AdminEditablePlace, uid: String): Map<String, Any?> {
        val cleanHighlights = place.highlightsKu
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(10)
        val validBannerKey = when (place.bannerKey) {
            "img_halabja_monument", "img_halabja_bazaar", "img_hawraman_ahmadawa" -> place.bannerKey
            else -> "img_hawraman_ahmadawa"
        }
        val cleanBase64 = place.customImageBase64?.trim()?.takeIf { it.isNotEmpty() }
        val cleanUrl = place.customImageUrl?.trim()?.takeIf { it.isNotEmpty() }
        return mapOf(
            "nameKu" to place.nameKu.trim().take(120),
            "subtitleKu" to place.subtitleKu.trim().take(200),
            "region" to place.region.name,
            "category" to place.category.name,
            "bestSeasonKu" to place.bestSeasonKu.trim().take(100),
            "distanceFromCenterKu" to place.distanceFromCenterKu.trim().take(100),
            "latitude" to place.latitude,
            "longitude" to place.longitude,
            "featured" to place.featured,
            "published" to place.published,
            "descriptionKu" to place.descriptionKu.trim().take(2000),
            "guideOverviewKu" to place.guideOverviewKu.trim().take(1000),
            "highlightsKu" to cleanHighlights,
            "visitorTipsKu" to place.visitorTipsKu.trim().take(1000),
            "bannerKey" to validBannerKey,
            "customImageBase64" to cleanBase64,
            "customImageUrl" to cleanUrl,
            "sortOrder" to place.sortOrder.coerceIn(0L, 10000L),
            "updatedBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    companion object {
        const val ADMIN_EMAIL = "rahandkhalil53@gmail.com"
        val BOOTSTRAPPED_ADMIN_EMAILS = setOf(
            "rahand.plus1@gmail.com",
            "rahandkhalil53@gmail.com"
        )
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_-]{1,128}$")

        fun isBootstrappedAdminEmail(email: String?): Boolean {
            if (email.isNullOrBlank()) return false
            return email.trim().lowercase() in BOOTSTRAPPED_ADMIN_EMAILS
        }

        fun defaultEditableRegions(): List<EditableRegion> =
            TouristRegion.entries
                .map { EditableRegion(region = it) }
                .sortedBy { it.sortOrder }

        fun isAuthorizedAdmin(user: FirebaseUser?): Boolean {
            if (user == null) return false
            return user.isEmailVerified && isBootstrappedAdminEmail(user.email)
        }
    }
}
