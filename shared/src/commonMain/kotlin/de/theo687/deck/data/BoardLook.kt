package de.theo687.deck.data

import de.theo687.deck.data.local.BoardEntity
import de.theo687.deck.data.local.TaskRow

/**
 * Eigene Anpassungen an Boards: Farbe und Reihenfolge. Sie gelten nur auf diesem Gerät und werden nie an den
 * Server geschickt, deshalb gehen sie auch bei geteilten Boards ohne Verwaltungsrecht.
 */
data class BoardLook(val colors: Map<Long, String> = emptyMap(), val order: List<Long> = emptyList()) {

    /** Sortiert nach der eigenen Reihenfolge (neue Boards hinten, in der bisherigen Folge) und setzt eigene Farben. */
    fun apply(boards: List<BoardEntity>): List<BoardEntity> {
        val rank = order.withIndex().associate { it.value to it.index }
        return boards.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
            .map { b -> colors[b.id]?.let { b.copy(color = it) } ?: b }
    }

    fun recolor(rows: List<TaskRow>): List<TaskRow> =
        if (colors.isEmpty()) rows else rows.map { r -> colors[r.boardId]?.let { r.copy(boardColor = it) } ?: r }

    /** [color] als „RRGGBB“; null stellt die Farbe vom Server wieder her. */
    fun withColor(boardId: Long, color: String?) =
        copy(colors = if (color == null) colors - boardId else colors + (boardId to color))

    /** Verschiebt ein Board um [delta] Plätze. [shown] ist die gerade sichtbare Reihenfolge. */
    fun moved(shown: List<Long>, boardId: Long, delta: Int): BoardLook {
        val list = shown.toMutableList()
        val from = list.indexOf(boardId)
        if (from < 0) return this
        list.add((from + delta).coerceIn(0, list.lastIndex), list.removeAt(from))
        return copy(order = list)
    }

    fun save(meta: KeyValueStore) {
        meta.putString(KEY_COLORS, colors.entries.joinToString(";") { "${it.key}=${it.value}" })
        meta.putString(KEY_ORDER, order.joinToString(","))
    }

    companion object {
        private const val KEY_COLORS = "board_colors"
        private const val KEY_ORDER = "board_order"

        fun load(meta: KeyValueStore) = BoardLook(
            colors = meta.getString(KEY_COLORS).orEmpty().split(";").mapNotNull { entry ->
                val parts = entry.split("=")
                val id = parts.firstOrNull()?.toLongOrNull()
                if (parts.size == 2 && id != null) id to parts[1] else null
            }.toMap(),
            order = meta.getString(KEY_ORDER).orEmpty().split(",").mapNotNull { it.toLongOrNull() },
        )
    }
}
