package com.fidanlik.app

import com.fidanlik.app.data.AccountInactiveException
import com.fidanlik.app.data.Order
import com.fidanlik.app.data.OrderItem
import com.fidanlik.app.data.Product
import com.fidanlik.app.data.ProfileMissingException
import com.fidanlik.app.data.STATUS_APPROVED
import com.fidanlik.app.data.STATUS_PENDING
import com.fidanlik.app.data.friendlyMessage
import com.fidanlik.app.data.remote.apiErrorMessage
import com.fidanlik.app.viewmodel.CartLine
import com.fidanlik.app.viewmodel.CartState
import com.fidanlik.app.viewmodel.careTips
import com.fidanlik.app.viewmodel.computeStats
import com.fidanlik.app.viewmodel.describeWeatherCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.UnknownHostException
import java.util.Date

class BusinessLogicUnitTest {

    @Test
    fun cartState_calculatesLineAndGrandTotals() {
        val olive = Product(id = "p1", name = "Zeytin Fidanı", price = 180.0, stock = 10, isOnSale = true)
        val lemon = Product(id = "p2", name = "Limon Fidanı", price = 240.0, stock = 5, isOnSale = true)

        val state = CartState(
            isLoading = false,
            lines = listOf(
                CartLine(olive, quantity = 2),
                CartLine(lemon, quantity = 1)
            )
        )

        assertEquals(360.0, state.lines[0].lineTotal, 0.001)
        assertEquals(600.0, state.total, 0.001)
    }

    @Test
    fun computeStats_aggregatesOrdersRevenueAndLowStock() {
        val now = Date()
        val orders = listOf(
            Order(
                id = "o1",
                userId = "u1",
                userName = "Ayşe",
                total = 360.0,
                status = STATUS_APPROVED,
                createdAt = now,
                items = listOf(OrderItem("p1", "Zeytin", 180.0, 2))
            ),
            Order(
                id = "o2",
                userId = "u2",
                userName = "Mehmet",
                total = 240.0,
                status = STATUS_PENDING,
                createdAt = now,
                items = listOf(
                    OrderItem("p1", "Zeytin", 180.0, 1),
                    OrderItem("p2", "Limon", 60.0, 1)
                )
            )
        )
        val products = listOf(
            Product(id = "p1", name = "Zeytin", stock = 2),
            Product(id = "p2", name = "Limon", stock = 0),
            Product(id = "p3", name = "Lavanta", stock = 15)
        )

        val stats = computeStats(orders, products)

        assertEquals(2, stats.totalOrders)
        assertEquals(1, stats.approvedOrders)
        assertEquals(1, stats.pendingOrders)
        assertEquals(360.0, stats.approvedRevenue, 0.001)
        assertEquals(240.0, stats.pendingAmount, 0.001)
        assertEquals(300.0, stats.averageOrder, 0.001)
        assertEquals("Zeytin", stats.topProducts.first().name)
        assertEquals(3L, stats.topProducts.first().quantity)
        assertEquals(7, stats.last7Days.size)
        assertEquals(listOf("Limon", "Zeytin"), stats.lowStock.map { it.name })
    }

    @Test
    fun computeStats_handlesEmptyOrdersSafely() {
        val stats = computeStats(emptyList(), emptyList())
        assertEquals(0, stats.totalOrders)
        assertEquals(0.0, stats.averageOrder, 0.001)
        assertTrue(stats.topProducts.isEmpty())
        assertTrue(stats.lowStock.isEmpty())
    }

    @Test
    fun weatherCareTips_returnsFrostHeatRainWindAndDefaultMessages() {
        val extremeTips = careTips(min = 1.0, max = 35.0, rain = 80.0, wind = 45.0)
        assertEquals(4, extremeTips.size)

        val normalTips = careTips(min = 12.0, max = 24.0, rain = 10.0, wind = 10.0)
        assertEquals(1, normalTips.size)
        assertTrue(normalTips.first().contains("normal sulama", ignoreCase = true))

        assertEquals("Açık", describeWeatherCode(0))
        assertEquals("Yağmurlu", describeWeatherCode(63))
        assertEquals("Bilinmiyor", describeWeatherCode(999))
    }

    @Test
    fun errorMappers_returnFriendlyTurkishMessagesForOfflineAndAuthErrors() {
        assertEquals("İnternet bağlantısı yok.", friendlyMessage(UnknownHostException()))
        assertEquals("İnternet bağlantısı yok.", friendlyMessage(IOException("timeout")))
        assertTrue(friendlyMessage(AccountInactiveException()).contains("pasif", ignoreCase = true))
        assertTrue(friendlyMessage(ProfileMissingException()).contains("silinmiş", ignoreCase = true))
        assertEquals(
            "İnternet bağlantısı yok ya da servise ulaşılamıyor.",
            apiErrorMessage(IOException("no network"))
        )
    }
}
