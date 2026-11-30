package com.example

import androidx.compose.ui.unit.dp
import com.example.model.CountdownBreakdown
import com.example.ui.layout.AdaptiveLayoutInfo
import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun `test 12 hour vs 24 hour breakdown formatting`() {
    val zdt = ZonedDateTime.of(2026, 12, 31, 15, 30, 0, 0, java.time.ZoneId.of("UTC"))
    val epoch = zdt.toInstant().toEpochMilli()

    val breakdown12 = CountdownBreakdown.compute(epoch, "UTC", is24Hour = false)
    val breakdown24 = CountdownBreakdown.compute(epoch, "UTC", is24Hour = true)

    assertTrue(breakdown12.formattedTargetTime.contains("PM") || breakdown12.formattedTargetTime.contains("pm"))
    assertEquals("15:30", breakdown24.formattedTargetTime)
  }

  @Test
  fun `test adaptive layout breakpoints for portrait landscape foldable and tablet`() {
    // Portrait phone / folded outer screen
    val portrait = AdaptiveLayoutInfo(maxWidth = 412.dp, maxHeight = 915.dp)
    assertEquals(1, portrait.gridColumnCount)
    assertFalse(portrait.useTwoPaneLayout)
    assertFalse(portrait.isLandscapeShort)

    // Landscape phone (wide, compact height)
    val landscapePhone = AdaptiveLayoutInfo(maxWidth = 844.dp, maxHeight = 390.dp)
    assertEquals(2, landscapePhone.gridColumnCount)
    assertTrue(landscapePhone.useTwoPaneLayout)
    assertTrue(landscapePhone.isLandscapeShort)
    assertTrue(landscapePhone.isCompactHeight)

    // Unfolded foldable inner screen (e.g. Pixel Fold / Galaxy Z Fold)
    val unfoldedFoldable = AdaptiveLayoutInfo(maxWidth = 740.dp, maxHeight = 720.dp)
    assertEquals(2, unfoldedFoldable.gridColumnCount)
    assertTrue(unfoldedFoldable.useTwoPaneLayout)
    assertTrue(unfoldedFoldable.isUnfoldedFoldableOrTablet)
    assertFalse(unfoldedFoldable.isLandscapeShort)

    // Large tablet in landscape
    val largeTablet = AdaptiveLayoutInfo(maxWidth = 1280.dp, maxHeight = 800.dp)
    assertEquals(3, largeTablet.gridColumnCount)
    assertTrue(largeTablet.useTwoPaneLayout)
    assertTrue(largeTablet.isUnfoldedFoldableOrTablet)
  }
}
