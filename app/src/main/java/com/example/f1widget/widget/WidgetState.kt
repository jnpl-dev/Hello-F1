package com.example.f1widget.widget

import com.example.f1widget.data.WidgetSnapshot
import com.example.f1widget.domain.formatUpdatedShort
import java.time.Duration
import java.time.Instant

class WidgetState(
    val snapshot: WidgetSnapshot,
    val now: Instant = Instant.now()
) {
    val updatedShort: String? = snapshot.updatedAt?.let(::formatUpdatedShort)

    private val stale: Boolean = snapshot.updatedAt?.let {
        Duration.between(it, now) >= Duration.ofHours(4)
    } ?: false

    val offline: Boolean = snapshot.hasCache && (snapshot.refreshFailed || stale)
    val loading: Boolean = !snapshot.hasCache && !snapshot.refreshFailed
    val error: Boolean = !snapshot.hasCache && snapshot.refreshFailed
    val errorNoConnection: Boolean = error && snapshot.refreshError == "network"

    val offlineShort: String = when {
        snapshot.refreshFailed -> "Couldn't refresh"
        updatedShort != null -> "Offline · $updatedShort"
        else -> "Offline"
    }

    val offlineLong: String = when {
        snapshot.refreshFailed && updatedShort != null -> "Couldn't refresh · $updatedShort"
        snapshot.refreshFailed -> "Couldn't refresh"
        updatedShort != null -> "Offline · $updatedShort"
        else -> "Offline"
    }

    val offlineUpdated: String = when {
        snapshot.refreshFailed -> "Couldn't refresh"
        updatedShort != null -> "Updated $updatedShort"
        else -> "Offline"
    }

    val offlineSentence: String = when {
        snapshot.refreshFailed && updatedShort != null -> "Couldn't refresh. Last updated $updatedShort"
        snapshot.refreshFailed -> "Couldn't refresh."
        updatedShort != null -> "Offline. Last updated $updatedShort"
        else -> "Offline"
    }
}
