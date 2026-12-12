package com.evemusic.app.i18n

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

/** English is the fallback; every text a user can read must also exist in Spanish. */
class TranslationsTest {

    private fun names(path: String): Set<String> {
        val file = listOf(File(path), File("app/$path")).first { it.exists() }
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val root = doc.documentElement
        return (0 until root.childNodes.length)
            .map { root.childNodes.item(it) }
            .filterIsInstance<Element>()
            .filter { it.getAttribute("translatable") != "false" }
            .map { it.getAttribute("name") }
            .toSet()
    }

    @Test
    fun `every English string has a Spanish translation and nothing extra`() {
        assertEquals(names("src/main/res/values/strings.xml"), names("src/main/res/values-es/strings.xml"))
    }
}
