package dev.PLACEHOLDER.app
import org.junit.Assert.*
import org.junit.Test
class InactiveHomeCategoryTest {
 @Test fun musicAndGamingAreActive() {
  assertFalse(isInactiveHomeCategory("Müzik"))
  assertFalse(isInactiveHomeCategory("Oyun"))
  assertFalse(isInactiveHomeCategory("Rulet"))
  assertFalse(isInactiveHomeCategory("Tümü"))
 }
}
