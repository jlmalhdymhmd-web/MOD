package com.example.util

import android.content.Context
import android.provider.ContactsContract
import com.example.model.DirectoryUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceContactEntry(
    val displayName: String,
    val rawPhone: String,
    val candidateHashes: Set<String>
)

data class DiscoveredFriend(
    val contactName: String,
    val directoryUser: DirectoryUser
)

object ContactsDiscoveryHelper {

    suspend fun readDeviceContacts(
        context: Context,
        defaultCountryCode: String = "+249"
    ): List<DeviceContactEntry> = withContext(Dispatchers.IO) {
        val entries = mutableListOf<DeviceContactEntry>()
        val seenNumbers = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                    val raw = if (phoneIdx >= 0) cursor.getString(phoneIdx).orEmpty().trim() else ""
                    if (raw.isBlank()) continue
                    val hashes = SecurityHashHelper.hashRawCandidateNumbers(raw, defaultCountryCode)
                    if (hashes.isNotEmpty() && seenNumbers.add(raw)) {
                        entries.add(
                            DeviceContactEntry(
                                displayName = name.ifBlank { raw },
                                rawPhone = raw,
                                candidateHashes = hashes
                            )
                        )
                    }
                }
            }
        }
        entries
    }

    fun matchDirectoryFriends(
        deviceContacts: List<DeviceContactEntry>,
        directoryUsers: List<DirectoryUser>,
        currentUid: String
    ): List<DiscoveredFriend> {
        if (deviceContacts.isEmpty() || directoryUsers.isEmpty()) return emptyList()
        val byHash = HashMap<String, DirectoryUser>()
        directoryUsers.forEach { user ->
            if (user.userId != currentUid && user.phoneHash.isNotBlank()) {
                byHash[user.phoneHash] = user
            }
        }
        if (byHash.isEmpty()) return emptyList()

        val matched = LinkedHashMap<String, DiscoveredFriend>()
        for (contact in deviceContacts) {
            for (h in contact.candidateHashes) {
                val peer = byHash[h]
                if (peer != null && !matched.containsKey(peer.userId)) {
                    matched[peer.userId] = DiscoveredFriend(
                        contactName = contact.displayName,
                        directoryUser = peer
                    )
                }
            }
        }
        return matched.values.toList()
    }
}
