package de.theo687.deck.ui.boards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChecklistTest {
    private val md = "Einleitung\n- [ ] Milch\n- [x] Brot\n  * [X] Käse\n- kein Punkt\n+ [ ] Eier"

    @Test fun parsesAllMarkerVariants() {
        val items = parseChecklist(md)
        assertEquals(listOf("Milch", "Brot", "Käse", "Eier"), items.map { it.text })
        assertEquals(listOf(false, true, true, false), items.map { it.checked })
        assertEquals(listOf(1, 2, 3, 5), items.map { it.lineIndex })
    }

    @Test fun progressCountsDoneOfTotal() {
        assertEquals(ChecklistProgress(2, 4), checklistProgress(md))
        assertNull(checklistProgress("nur Text\n- Aufzählung"))
    }

    @Test fun toggleChangesOnlyThatLine() {
        assertEquals("Einleitung\n- [x] Milch\n- [x] Brot\n  * [X] Käse\n- kein Punkt\n+ [ ] Eier", toggleChecklistLine(md, 1))
        assertEquals(md.replace("- [x] Brot", "- [ ] Brot"), toggleChecklistLine(md, 2))
        assertEquals(md, toggleChecklistLine(md, 4))
        assertEquals(md, toggleChecklistLine(md, 99))
    }

    @Test fun appendAndRemove() {
        assertEquals("- [ ] Neu", appendChecklistItem("", " Neu "))
        assertEquals("a\n- [ ] Neu", appendChecklistItem("a\n", "Neu"))
        assertEquals("a\n- [ ] y", removeChecklistLine("a\n- [ ] x\n- [ ] y", 1))
    }
}
