package de.theo687.deck.ui.boards

/**
 * Markdown-Aufgabenlisten in Kartenbeschreibungen (`- [ ]` / `- [x]`), kompatibel zu Deck im Web:
 * Aufzählungszeichen `-`, `*` oder `+`, optional eingerückt, Kästchen mit Leerzeichen oder x/X.
 */
data class ChecklistItem(val lineIndex: Int, val text: String, val checked: Boolean)

data class ChecklistProgress(val done: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total
}

private val ITEM = Regex("""^(\s*[-*+]\s+)\[([ xX])](\s+)(.*)$""")

fun parseChecklist(description: String): List<ChecklistItem> =
    description.split('\n').mapIndexedNotNull { i, line ->
        ITEM.matchEntire(line.trimEnd('\r'))?.let { m ->
            ChecklistItem(i, m.groupValues[4], m.groupValues[2].isNotBlank())
        }
    }

fun checklistProgress(description: String): ChecklistProgress? {
    val items = parseChecklist(description)
    return if (items.isEmpty()) null else ChecklistProgress(items.count { it.checked }, items.size)
}

/** Setzt/entfernt das Häkchen genau in der Zeile [lineIndex]; alles andere bleibt unverändert. */
fun toggleChecklistLine(description: String, lineIndex: Int): String {
    val lines = description.split('\n').toMutableList()
    val line = lines.getOrNull(lineIndex) ?: return description
    val m = ITEM.matchEntire(line.trimEnd('\r')) ?: return description
    val mark = if (m.groupValues[2].isBlank()) "x" else " "
    val cr = if (line.endsWith('\r')) "\r" else ""
    lines[lineIndex] = "${m.groupValues[1]}[$mark]${m.groupValues[3]}${m.groupValues[4]}$cr"
    return lines.joinToString("\n")
}

/** Hängt einen neuen offenen Punkt ans Ende der Beschreibung an. */
fun appendChecklistItem(description: String, text: String): String {
    val item = "- [ ] ${text.trim()}"
    return if (description.isBlank()) item else description.trimEnd('\n') + "\n" + item
}

/** Entfernt die Zeile [lineIndex], falls sie ein Listenpunkt ist. */
fun removeChecklistLine(description: String, lineIndex: Int): String {
    val lines = description.split('\n').toMutableList()
    val line = lines.getOrNull(lineIndex) ?: return description
    if (!ITEM.matches(line.trimEnd('\r'))) return description
    lines.removeAt(lineIndex)
    return lines.joinToString("\n")
}
