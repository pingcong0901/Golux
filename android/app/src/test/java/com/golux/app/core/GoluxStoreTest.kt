package com.golux.app.core

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Demo-flow rules from GOLUX-DEMO-001 (A2–A4, B3, C1–C3). */
class GoluxStoreTest {
    private val s = GoluxStore

    @Before fun setUp() = s.resetDemo()
    @After fun tearDown() = s.resetDemo()

    @Test fun demoIdsAreValidAndFixed() {
        val ids = s.customers.map { it.id } + s.drivers.map { it.id } + s.companies.map { it.id } + s.orders.map { it.id } + s.admin.id
        ids.forEach { assertTrue(it, GoluxId.isValid(it)) }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(GoluxId.demo(GoluxId.Kind.DRIVER, 1), s.meDriver.id)
        val phones = s.drivers.map { it.phone }
        s.resetDemo()
        assertEquals(ids.dropLast(1), s.customers.map { it.id } + s.drivers.map { it.id } + s.companies.map { it.id } + s.orders.map { it.id })
        assertEquals(phones, s.drivers.map { it.phone })
    }

    @Test fun demoIdMatchesIosVector() {
        // Same value is asserted in ios/GoluxTests/GoluxIDTests.swift.
        assertEquals("ORD-00Y2CW0001H", GoluxId.demo(GoluxId.Kind.ORDER, 1))
        assertEquals("DRV-00Y2CW0001S", GoluxId.demo(GoluxId.Kind.DRIVER, 1))
    }

    @Test fun bookingFlowsThroughAllRoles() {
        val balance = s.balance
        val fare = s.fare(ServiceType.AIRPORT, null, VehicleClass.MPV, 4)
        val o = s.book(ServiceType.AIRPORT, " KLIA2 ", "Four Seasons Hotel Kuala Lumpur", System.currentTimeMillis(), 4, fare.total, VehicleClass.MPV, PaymentMethod.CARD)
        assertEquals("KLIA2", o.pickup)
        assertTrue(s.customerOrders.any { it.id == o.id })
        assertTrue(s.companyOrders.any { it.id == o.id && it.status == OrderStatus.PENDING })
        assertTrue(s.visibleDriverRequests.any { it.id == o.id })

        s.assign(o.id, s.meDriver.id)                       // company dispatch
        assertEquals(OrderStatus.ACCEPTED, s.order(o.id)!!.status)
        assertFalse(s.visibleDriverRequests.any { it.id == o.id })
        assertTrue(s.driverOrders.any { it.id == o.id })

        s.startTrip(o.id)
        assertTrue(s.meDriver.onTrip)
        s.completeTrip(o.id)
        assertFalse(s.meDriver.onTrip)
        assertEquals(OrderStatus.COMPLETED, s.order(o.id)!!.status)
        assertEquals(balance + s.driverShare(fare.total), s.balance, 0.001)
        assertEquals(o.id, s.transactions.first().orderId)
        s.completeTrip(o.id)                                // idempotent
        assertEquals(balance + s.driverShare(fare.total), s.balance, 0.001)

        assertNotNull(s.lookup(o.id.lowercase()))          // platform search
    }

    @Test fun withdrawAndReset() {
        val initial = s.balance
        s.withdraw(initial)
        assertEquals(0.0, s.balance, 0.001)
        s.driverOnline = false
        s.setVerification(s.drivers.last().id, Verification.VERIFIED)
        s.resetDemo()
        assertEquals(initial, s.balance, 0.001)
        assertTrue(s.driverOnline)
        assertEquals(2, s.pendingReviews)
        assertEquals(10, s.orders.size)
    }

    @Test fun fareDependsOnVehicleAndPassengers() {
        val sedan = s.fare(ServiceType.AIRPORT, null, VehicleClass.SEDAN, 2)
        val mpv = s.fare(ServiceType.AIRPORT, null, VehicleClass.MPV, 2)
        val mpv5 = s.fare(ServiceType.AIRPORT, null, VehicleClass.MPV, 5)
        assertEquals(148.0, sedan.total, 0.001)
        assertTrue(mpv.total > sedan.total)
        assertEquals(mpv.total + 60, mpv5.total, 0.001)
    }
}
