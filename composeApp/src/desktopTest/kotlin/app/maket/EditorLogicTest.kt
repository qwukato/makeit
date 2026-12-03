package app.maket

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import app.maket.editor.EditorState
import app.maket.editor.Handle
import app.maket.editor.Tool
import app.maket.editor.*
import app.maket.model.NodeType
import app.maket.model.ZOrder
import app.maket.model.createDocument
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditorLogicTest {
    private fun state(): EditorState = EditorState(Samples.doc()).apply {
        settings = app.maket.data.AppSettings(smartGuides = false)
        canvasSize = Size(1200f, 900f)
        scale = 1f
        offset = Offset.Zero
    }

    @Test
    fun autoLayoutStacksChildren() {
        val s = state()
        val list = s.nodeMap.getValue("list")
        val r0 = s.nodeMap.getValue("row0")
        val r1 = s.nodeMap.getValue("row1")
        assertEquals(list.x + 16f, r0.x)
        assertEquals(list.y + 16f, r0.y)
        assertEquals(r0.y + 56f + 8f, r1.y)
        assertEquals(16f * 2 + 56f * 3 + 8f * 2, list.h)
    }

    @Test
    fun createMoveUndoRedo() {
        val s = state()
        s.createAt(Offset(1000f, 100f), Tool.RECT)
        val id = s.selection.single()
        val n = s.nodeMap.getValue(id)
        assertEquals(NodeType.RECT, n.type)
        assertEquals(100f, n.w)
        s.beginMove(Offset(1000f, 100f))
        s.updateMove(Offset(1050f, 120f), shift = false)
        s.endMove(Offset(1050f, 120f))
        val moved = s.nodeMap.getValue(id)
        assertEquals(n.x + 50f, moved.x)
        assertEquals(n.y + 20f, moved.y)
        s.undo()
        assertEquals(n.x, s.nodeMap.getValue(id).x)
        s.undo()
        assertNull(s.nodeMap[id])
        s.redo()
        s.redo()
        assertEquals(n.x + 50f, s.nodeMap.getValue(id).x)
    }

    @Test
    fun movingFrameMovesChildren() {
        val s = state()
        s.selection = setOf("f1")
        val before = s.nodeMap.getValue("title")
        s.beginMove(Offset(10f, 10f))
        s.updateMove(Offset(110f, 10f), shift = false)
        s.endMove(Offset(110f, 10f))
        assertEquals(before.x + 100f, s.nodeMap.getValue("title").x)
    }

    @Test
    fun dropIntoFrameReparents() {
        val s = state()
        s.createAt(Offset(1000f, 500f), Tool.ELLIPSE)
        val id = s.selection.single()
        assertNull(s.nodeMap.getValue(id).parentId)
        s.beginMove(Offset(1000f, 500f))
        s.updateMove(Offset(600f, 500f), shift = false)
        s.endMove(Offset(600f, 500f))
        assertEquals("f2", s.nodeMap.getValue(id).parentId)
    }

    @Test
    fun resizeFromCorner() {
        val s = state()
        s.selection = setOf("avatar")
        val a = s.nodeMap.getValue("avatar")
        s.beginResize(Handle(false, 1, 1), Offset(a.x + a.w, a.y + a.h))
        s.updateResize(Offset(a.x + a.w + 20f, a.y + a.h + 10f), shift = false, alt = false)
        s.endResize()
        val r = s.nodeMap.getValue("avatar")
        assertEquals(a.x, r.x)
        assertEquals(a.w + 20f, r.w)
        assertEquals(a.h + 10f, r.h)
    }

    @Test
    fun groupAndUngroup() {
        val s = state()
        s.selection = setOf("btn", "btnText")
        s.group()
        val g = s.nodeMap.getValue(s.selection.single())
        assertEquals(NodeType.GROUP, g.type)
        assertEquals("f1", g.parentId)
        assertEquals(g.id, s.nodeMap.getValue("btn").parentId)
        assertEquals(s.nodeMap.getValue("btn").x, g.x)
        // clicking a child selects the group
        val hit = s.hitTest(Offset(30f, 370f), false)
        assertNotNull(hit)
        assertEquals(g.id, s.selectable(hit, false).id)
        s.ungroup()
        assertEquals("f1", s.nodeMap.getValue("btn").parentId)
        assertNull(s.nodeMap[g.id])
    }

    @Test
    fun hitTestFindsTopmost() {
        val s = state()
        val hit = s.hitTest(Offset(50f, 170f), false)
        assertEquals("cardText", hit?.id)
        val emptyTopFrame = s.hitTest(Offset(200f, 880f), false)
        assertNull(emptyTopFrame)
    }

    @Test
    fun duplicateCopyPaste() {
        val s = state()
        s.selection = setOf("card")
        s.duplicate()
        val copyId = s.selection.single()
        val c = s.nodeMap.getValue(copyId)
        assertEquals("f1", c.parentId)
        assertEquals(s.nodeMap.getValue("card").x + 16f, c.x)
        s.copy()
        s.paste()
        assertEquals(1, s.selection.size)
        assertTrue(s.selection.single() != copyId)
    }

    @Test
    fun reorderAndDelete() {
        val s = state()
        s.selection = setOf("bar")
        s.reorder(ZOrder.FRONT)
        val kids = s.nodes.filter { it.parentId == "f1" }
        assertEquals("bar", kids.last().id)
        s.deleteSelection()
        assertNull(s.nodeMap["bar"])
        s.undo()
        assertNotNull(s.nodeMap["bar"])
    }

    @Test
    fun rotateNode() {
        val s = state()
        s.selection = setOf("star")
        s.setRotation(45f)
        assertEquals(45f, s.nodeMap.getValue("star").rotation)
    }

    @Test
    fun penCreatesClosedPath() {
        val s = state()
        s.tool = Tool.PEN
        s.penTap(Offset(1000f, 100f))
        s.penTap(Offset(1100f, 100f))
        s.penTap(Offset(1050f, 200f))
        s.penTap(Offset(1000f, 100f))
        val n = s.nodeMap.getValue(s.selection.single())
        assertEquals(NodeType.PATH, n.type)
        assertTrue(n.closed)
        assertEquals(100f, n.w)
        assertEquals(100f, n.h)
    }

    @Test
    fun newDocumentFromTemplate() {
        val d = createDocument("Тест", app.maket.model.DocTemplates[1], 0L)
        assertEquals(1, d.pages.single().nodes.size)
        assertEquals(NodeType.FRAME, d.pages.single().nodes.single().type)
    }

    @Test
    fun shapeBuilderSplitsRectByLine() {
        val s = state()
        val rect = app.maket.model.Node("sbR", NodeType.RECT, "R", null, 2000f, 2000f, 200f, 100f, fills = listOf(app.maket.model.Fill(0xFF6750A4)))
        val line = app.maket.model.Node("sbL", NodeType.LINE, "L", null, 2100f, 1950f, 0f, 200f, points = listOf(app.maket.model.Pt(0f, 0f), app.maket.model.Pt(0f, 200f)))
        s.commit(s.nodes + rect + line)
        s.selection = setOf("sbR", "sbL")
        s.startShapeBuilderForTest()
        val sb = assertNotNull(s.shapeBuilder)
        assertEquals(2, sb.regions.size)
        s.shapeBuilderTapForTest(Offset(2050f, 2050f))
        s.shapeBuilderRemove()
        s.shapeBuilderApply()
        assertNull(s.nodeMap["sbR"])
        assertNull(s.nodeMap["sbL"])
        val made = s.selection.map { s.nodeMap.getValue(it) }
        assertEquals(1, made.size)
        assertEquals(NodeType.PATH, made[0].type)
        assertTrue(made[0].x > 2095f && made[0].w < 105f)
    }

    @Test
    fun editPathPoint() {
        val s = state()
        val p = app.maket.model.Node("pp", NodeType.PATH, "P", null, 100f, 100f, 100f, 100f, points = listOf(app.maket.model.Pt(0f, 0f), app.maket.model.Pt(100f, 100f)))
        s.commit(s.nodes + p)
        s.startPointEditingForTest("pp")
        s.movePathPoint(1, Offset(300f, 150f), record = true)
        val n = s.nodeMap.getValue("pp")
        assertEquals(200f, n.w)
        assertEquals(50f, n.h)
    }
}
