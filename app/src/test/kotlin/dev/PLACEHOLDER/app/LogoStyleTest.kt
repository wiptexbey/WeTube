package dev.PLACEHOLDER.app

import org.junit.Assert.*
import org.junit.Test

class LogoStyleTest {
    @Test fun svgKeepsGeometryAndUsesSelectedColor() {
        LogoStyle.entries.forEach { style ->
            val svg = style.svg(0xFFCC2244.toInt())
            val doc = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(svg.byteInputStream())
            assertEquals("svg", doc.documentElement.nodeName)
            assertEquals("0 0 512 512", doc.documentElement.getAttribute("viewBox"))
            assertTrue(svg.contains("#cc2244"))
            assertTrue(svg.contains(style.path))
        }
    }
}
