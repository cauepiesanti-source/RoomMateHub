package com.example.roommatehub

import com.example.roommatehub.ui.screens.formatListingPrice
import org.junit.Assert.assertEquals
import org.junit.Test

class ListingFeedPriceTest {
    @Test
    fun priceUsesBrazilianReaisAndCents() {
        assertEquals("R$ 3.850,75", formatListingPrice(385075L).replace('\u00A0', ' '))
        assertEquals("R$ 0,00", formatListingPrice(0L).replace('\u00A0', ' '))
    }
}
