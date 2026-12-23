package com.golux.app.core

import com.golux.app.R
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** GOLUX-FE-001: accounts, review gate, order lifecycle extras, notices. */
class AccountFlowTest {
    private val s = GoluxStore

    @Before fun setUp() = s.resetDemo()
    @After fun tearDown() = s.resetDemo()

    @Test fun phoneNormalisation() {
        assertEquals("120000101", s.normalizePhone("+60 12-000 0101"))
        assertEquals("120000101", s.normalizePhone("012-000 0101"))
        assertEquals("120000101", s.normalizePhone("12 000 0101"))
        assertEquals("+60 12-345 6789", s.displayPhone("0123456789"))
        assertTrue(s.isValidPhone("12-345 6789"))
        assertFalse(s.isValidPhone("123"))
    }

    @Test fun existingPhonesSignIntoTheirAccounts() {
        assertEquals(GoluxStore.Account(Role.CUSTOMER, s.customers[0].id), s.findAccount("012-000 0101"))
        assertEquals(Role.DRIVER, s.findAccount(s.drivers[2].phone)!!.role)
        assertEquals(Role.COMPANY, s.findAccount(s.companies[1].phone)!!.role)
        assertEquals(Role.ADMIN, s.findAccount("+60 12-000 0001")!!.role)
        assertNull(s.findAccount("12-999 8888"))
    }

    @Test fun newCustomerRegistersAndBooks() {
        val c = s.registerCustomer("12-999 8888", " Test User ", "")
        assertTrue(GoluxId.isValid(c.id))
        assertEquals("Test User", c.name)
        assertEquals(GoluxStore.Account(Role.CUSTOMER, c.id), s.findAccount("0129998888"))
        s.activate(Role.CUSTOMER, c.id)
        assertEquals(GoluxStore.Gate.OK, s.gate(Role.CUSTOMER, c.id))
        assertEquals(c.id, s.me.id)
        assertTrue(s.customerOrders.isEmpty())
        val o = s.book(ServiceType.AIRPORT, "KLIA2", "KLCC", System.currentTimeMillis(), 2, 148.0, VehicleClass.SEDAN, PaymentMethod.CARD)
        assertEquals(c.id, o.customerId)
        assertEquals(listOf(o.id), s.customerOrders.map { it.id })
        // The company and its drivers are told about the new order.
        assertTrue(s.conversations(Role.COMPANY).any { it.previewRes == R.string.msg_new_order_id && it.previewArg == o.id })
    }

    @Test fun driverWaitsForApprovalThenSignsIn() {
        val d = s.registerDriver("12-777 6666", "New Driver", "900101-14-0001", "d123", "Toyota Vellfire", "vab 1", s.companies[0].id)
        assertEquals("VAB 1", d.plate)
        assertEquals(GoluxStore.Gate.PENDING, s.gate(Role.DRIVER, d.id))
        assertTrue(s.conversations(Role.ADMIN).any { it.previewRes == R.string.msg_new_application && it.previewArg == "New Driver" })
        s.setVerification(d.id, Verification.REJECTED)
        assertEquals(GoluxStore.Gate.REJECTED, s.gate(Role.DRIVER, d.id))
        s.resubmit(d.id)
        assertEquals(GoluxStore.Gate.PENDING, s.gate(Role.DRIVER, d.id))
        s.setVerification(d.id, Verification.VERIFIED)
        assertEquals(GoluxStore.Gate.OK, s.gate(Role.DRIVER, d.id))
        assertEquals(4, s.documentsOf(d.id).size)
        s.activate(Role.DRIVER, d.id)
        assertTrue(s.conversations(Role.DRIVER).any { it.previewRes == R.string.msg_approved })
    }

    @Test fun companyRegistrationAndSuspension() {
        val c = s.registerCompany("12-555 4444", "Test Fleet", "202501999999", "Ipoh", "Contact")
        assertEquals(GoluxStore.Gate.PENDING, s.gate(Role.COMPANY, c.id))
        s.setVerification(c.id, Verification.VERIFIED)
        assertEquals(GoluxStore.Gate.OK, s.gate(Role.COMPANY, c.id))
        s.setSuspended(c.id, true)
        assertEquals(GoluxStore.Gate.SUSPENDED, s.gate(Role.COMPANY, c.id))
        s.setSuspended(c.id, false)
        assertEquals(GoluxStore.Gate.OK, s.gate(Role.COMPANY, c.id))
    }

    @Test fun deleteAccountRemovesItButKeepsOrders() {
        val c = s.customers[1]
        val orders = s.orders.count { it.customerId == c.id }
        s.deleteAccount(Role.CUSTOMER, c.id)
        assertNull(s.customer(c.id))
        assertNull(s.findAccount(c.phone))
        assertEquals(GoluxStore.Gate.MISSING, s.gate(Role.CUSTOMER, c.id))
        assertEquals(orders, s.orders.count { it.customerId == c.id })
        s.deleteAccount(Role.ADMIN, s.admin.id) // no-op
        assertEquals(GoluxStore.Gate.OK, s.gate(Role.ADMIN, s.admin.id))
    }

    @Test fun tripWithArrivalAndRating() {
        val o = s.orders[0]
        s.activate(Role.CUSTOMER, o.customerId)
        s.accept(o.id)
        s.arrive(o.id)
        assertEquals(OrderStatus.ARRIVED, s.order(o.id)!!.status)
        assertTrue(s.conversations(Role.CUSTOMER).any { it.previewRes == R.string.msg_driver_arrived })
        s.startTrip(o.id)
        s.completeTrip(o.id)
        val before = s.meDriver.ratingCount
        s.rate(o.id, 4, listOf(ReviewTag.CLEAN), " nice ")
        assertEquals(4, s.reviewOf(o.id)!!.stars)
        assertEquals("nice", s.reviewOf(o.id)!!.comment)
        assertEquals(before + 1, s.meDriver.ratingCount)
        s.rate(o.id, 1, emptyList(), "")       // only once
        assertEquals(4, s.reviewOf(o.id)!!.stars)
        assertTrue(s.reviewsFor(s.meDriver.id).any { it.orderId == o.id })
    }

    @Test fun cannotRateUnfinishedTrip() {
        s.rate(s.orders[2].id, 5, emptyList(), "")
        assertNull(s.reviewOf(s.orders[2].id))
    }

    @Test fun cancelWithReasonNotifiesOtherParties() {
        val o = s.orders[2] // accepted, has driver
        s.cancel(o.id, CancelReason.WRONG_DETAILS, Role.CUSTOMER)
        assertEquals(OrderStatus.CANCELLED, s.order(o.id)!!.status)
        assertEquals(CancelReason.WRONG_DETAILS, s.order(o.id)!!.cancelReason)
        s.activate(Role.DRIVER, o.driverId!!)
        assertTrue(s.conversations(Role.DRIVER).any { it.previewRes == R.string.msg_order_cancelled && it.previewArg == o.id })
        s.cancel(o.id, CancelReason.OTHER) // already cancelled → unchanged
        assertEquals(CancelReason.WRONG_DETAILS, s.order(o.id)!!.cancelReason)
    }

    @Test fun reassignKeepsStatus() {
        val o = s.orders[2]
        s.assign(o.id, s.drivers[2].id)
        assertEquals(s.drivers[2].id, s.order(o.id)!!.driverId)
        assertEquals(OrderStatus.ACCEPTED, s.order(o.id)!!.status)
    }

    @Test fun announcementsReachTheirAudience() {
        s.publish("Title", "Body", Role.DRIVER)
        assertTrue(s.conversations(Role.DRIVER).any { it.title == "Title" && it.previewText == "Body" })
        assertFalse(s.conversations(Role.CUSTOMER).any { it.title == "Title" })
        s.publish("All", "Everyone", null)
        listOf(Role.CUSTOMER, Role.DRIVER, Role.COMPANY).forEach { r -> assertTrue(s.conversations(r).any { it.title == "All" }) }
        s.publish(" ", "x", null)
        assertEquals(4, s.notices.count { it.title != null })
    }

    @Test fun unreadClearsWhenOpened() {
        val before = s.unreadCount(Role.CUSTOMER)
        assertTrue(before > 0)
        val first = s.conversations(Role.CUSTOMER).first { it.unread > 0 }
        s.markRead(first.id)
        assertEquals(before - first.unread, s.unreadCount(Role.CUSTOMER))
    }

    @Test fun placesBankAndWithdraw() {
        assertEquals(2, s.myPlaces.size)
        s.addPlace(PlaceKind.HOME, "", "New Home Address")
        assertEquals(2, s.myPlaces.size) // home replaced
        assertEquals("New Home Address", s.myPlaces.first { it.kind == PlaceKind.HOME }.address)
        s.addPlace(PlaceKind.OTHER, "Gym", "Somewhere")
        assertEquals(3, s.myPlaces.size)
        s.removePlace(s.myPlaces.last().id)
        assertEquals(2, s.myPlaces.size)

        val a = s.addBankAccount("CIMB", "1234 5678 9012")
        assertEquals("9012", a.last4)
        s.withdraw(100.0, a)
        assertEquals("CIMB •••• 9012", s.transactions.first().note)
    }

    @Test fun chartsHaveSevenDays() {
        val e = s.dailyEarnings(7)
        assertEquals(7, e.size)
        assertTrue(e.sum() > 0)
        assertEquals(7, s.companyDailyRevenue(7).size)
    }

    @Test fun resetClearsNewState() {
        s.registerCustomer("12-999 8888", "X", "")
        s.publish("T", "B", null)
        s.addBankAccount("RHB", "11112222")
        s.resetDemo()
        assertNull(s.findAccount("12-999 8888"))
        assertTrue(s.notices.isEmpty())
        assertEquals(1, s.myBankAccounts.size)
        assertEquals(s.customers[0].id, s.me.id)
    }
}
