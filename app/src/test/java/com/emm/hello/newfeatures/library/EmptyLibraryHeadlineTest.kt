package com.emm.hello.newfeatures.library

import com.google.common.truth.Truth.assertThat
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Test
import org.w3c.dom.Element
import org.w3c.dom.NodeList

class EmptyLibraryHeadlineTest {

    @Test
    fun `the English headline contains the word it underlines`() {
        assertHeadlineContainsAccentWord(valuesFolder = "values")
    }

    @Test
    fun `the Spanish headline contains the word it underlines`() {
        assertHeadlineContainsAccentWord(valuesFolder = "values-es")
    }

    private fun assertHeadlineContainsAccentWord(valuesFolder: String) {
        val strings: Map<String, String> = readStrings(valuesFolder)

        assertThat(strings.getValue("library_empty_headline"))
            .contains(strings.getValue("library_empty_accent_word"))
    }

    private fun readStrings(valuesFolder: String): Map<String, String> {
        val stringsFile = File("src/main/res/$valuesFolder/strings.xml")
        val elements: NodeList = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(stringsFile)
            .getElementsByTagName("string")

        return (0 until elements.length)
            .map { index -> elements.item(index) as Element }
            .associate { element -> element.getAttribute("name") to element.textContent }
    }
}
