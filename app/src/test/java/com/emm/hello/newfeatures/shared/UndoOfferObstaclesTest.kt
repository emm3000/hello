package com.emm.hello.newfeatures.shared

import androidx.compose.ui.geometry.Rect
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class UndoOfferObstaclesTest {

    private val obstacles = UndoOfferObstacles()

    @Test
    fun `with nothing in the way the offer rests at the bottom`() {
        assertThat(offerBottom()).isEqualTo(2300)
    }

    @Test
    fun `the offer sits directly above the bottom actions`() {
        obstacles.report("save", area(top = 2116, bottom = 2274))

        assertThat(offerBottom()).isEqualTo(2116)
    }

    @Test
    fun `bottom actions that end just inside the space of the offer still push it up`() {
        obstacles.report("save", area(top = 1950, bottom = 2101))

        assertThat(offerBottom()).isEqualTo(1950)
    }

    @Test
    fun `an action higher on the screen does not move the offer`() {
        obstacles.report("new deck", area(top = 900, bottom = 1026))

        assertThat(offerBottom()).isEqualTo(2300)
    }

    @Test
    fun `the offer clears a message that is itself above the bottom actions`() {
        obstacles.report("message", area(top = 1916, bottom = 2116))
        obstacles.report("save", area(top = 2116, bottom = 2274))

        assertThat(offerBottom()).isEqualTo(1916)
    }

    @Test
    fun `an area with no size does not move the offer`() {
        obstacles.report("message", area(top = 2250, bottom = 2250))

        assertThat(offerBottom()).isEqualTo(2300)
    }

    @Test
    fun `an action that left the screen no longer moves the offer`() {
        obstacles.report("save", area(top = 2116, bottom = 2274))
        obstacles.forget("save")

        assertThat(offerBottom()).isEqualTo(2300)
    }

    @Test
    fun `the offer never leaves the top of the screen`() {
        obstacles.report("save", area(top = 150, bottom = 2274))

        assertThat(offerBottom()).isEqualTo(200)
    }

    private fun offerBottom(): Int = obstacles.offerBottom(restingBottom = 2300, offerHeight = 200)

    private fun area(top: Int, bottom: Int): Rect =
        Rect(left = 0f, top = top.toFloat(), right = 1080f, bottom = bottom.toFloat())
}
