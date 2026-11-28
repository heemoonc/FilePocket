package com.filepocket.app

/** ExternalStorageProvider grants survive unplugging; a grant does not prove the volume is mounted. */
internal object MountedVolumeIds {
    fun contains(documentId: String, mountedIds: List<String>): Boolean =
        mountedIds.any { it.equals(documentId.substringBefore(':'), ignoreCase = true) }
}
