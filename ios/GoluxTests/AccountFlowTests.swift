import XCTest
@testable import Golux

/// GOLUX-FE-001: accounts, review gate, order lifecycle extras, notices (mirrors Android AccountFlowTest).
final class AccountFlowTests: XCTestCase {
    private let s = GoluxStore.shared

    override func setUp() { s.resetDemo() }
    override func tearDown() { s.resetDemo() }

    func testPhoneNormalisation() {
        XCTAssertEqual(GoluxStore.normalizePhone("+60 12-000 0101"), "120000101")
        XCTAssertEqual(GoluxStore.normalizePhone("012-000 0101"), "120000101")
        XCTAssertEqual(GoluxStore.normalizePhone("12 000 0101"), "120000101")
        XCTAssertEqual(GoluxStore.displayPhone("0123456789"), "+60 12-345 6789")
        XCTAssertTrue(GoluxStore.isValidPhone("12-345 6789"))
        XCTAssertFalse(GoluxStore.isValidPhone("123"))
    }

    func testExistingPhonesSignIntoTheirAccounts() {
        XCTAssertEqual(s.findAccount(phone: "012-000 0101"), .init(role: .customer, id: s.customers[0].id))
        XCTAssertEqual(s.findAccount(phone: s.drivers[2].phone)?.role, .driver)
        XCTAssertEqual(s.findAccount(phone: s.companies[1].phone)?.role, .company)
        XCTAssertEqual(s.findAccount(phone: "+60 12-000 0001")?.role, .admin)
        XCTAssertNil(s.findAccount(phone: "12-999 8888"))
    }

    func testNewCustomerRegistersAndBooks() {
        let c = s.registerCustomer(phone: "12-999 8888", name: " Test User ", email: "")
        XCTAssertTrue(GoluxID.isValid(c.id))
        XCTAssertEqual(c.name, "Test User")
        XCTAssertEqual(s.findAccount(phone: "0129998888"), .init(role: .customer, id: c.id))
        s.activate(.customer, id: c.id)
        XCTAssertEqual(s.gate(.customer, id: c.id), .ok)
        XCTAssertEqual(s.me.id, c.id)
        XCTAssertTrue(s.customerOrders.isEmpty)
        let o = s.book(.airport, pickup: "KLIA2", dropoff: "KLCC", time: Date(), passengers: 2, price: 148,
                       vehicle: .sedan, payment: .card)
        XCTAssertEqual(o.customerID, c.id)
        XCTAssertEqual(s.customerOrders.map(\.id), [o.id])
        XCTAssertTrue(s.conversations(for: .company).contains { $0.previewKey == "msg_new_order_id" && $0.previewArg == o.id })
    }

    func testDriverWaitsForApprovalThenSignsIn() {
        let d = s.registerDriver(phone: "12-777 6666", name: "New Driver", ic: "900101-14-0001", license: "d123",
                                 vehicle: "Toyota Vellfire", plate: "vab 1", companyID: s.companies[0].id)
        XCTAssertEqual(d.plate, "VAB 1")
        XCTAssertEqual(s.gate(.driver, id: d.id), .pending)
        XCTAssertTrue(s.conversations(for: .admin).contains { $0.previewKey == "msg_new_application" && $0.previewArg == "New Driver" })
        s.setVerification(d.id, .rejected)
        XCTAssertEqual(s.gate(.driver, id: d.id), .rejected)
        s.resubmit(d.id)
        XCTAssertEqual(s.gate(.driver, id: d.id), .pending)
        s.setVerification(d.id, .verified)
        XCTAssertEqual(s.gate(.driver, id: d.id), .ok)
        XCTAssertEqual(s.documentsOf(d.id).count, 4)
        s.activate(.driver, id: d.id)
        XCTAssertTrue(s.conversations(for: .driver).contains { $0.previewKey == "msg_approved" })
    }

    func testCompanyRegistrationAndSuspension() {
        let c = s.registerCompany(phone: "12-555 4444", name: "Test Fleet", ssm: "202501999999", city: "Ipoh", contact: "Contact")
        XCTAssertEqual(s.gate(.company, id: c.id), .pending)
        s.setVerification(c.id, .verified)
        XCTAssertEqual(s.gate(.company, id: c.id), .ok)
        s.setSuspended(c.id, true)
        XCTAssertEqual(s.gate(.company, id: c.id), .suspended)
        s.setSuspended(c.id, false)
        XCTAssertEqual(s.gate(.company, id: c.id), .ok)
    }

    func testDeleteAccountRemovesItButKeepsOrders() {
        let c = s.customers[1]
        let orders = s.orders.filter { $0.customerID == c.id }.count
        s.deleteAccount(.customer, id: c.id)
        XCTAssertNil(s.customer(c.id))
        XCTAssertNil(s.findAccount(phone: c.phone))
        XCTAssertEqual(s.gate(.customer, id: c.id), .missing)
        XCTAssertEqual(s.orders.filter { $0.customerID == c.id }.count, orders)
        s.deleteAccount(.admin, id: s.admin.id)
        XCTAssertEqual(s.gate(.admin, id: s.admin.id), .ok)
    }

    func testTripWithArrivalAndRating() {
        let o = s.orders[0]
        s.activate(.customer, id: o.customerID)
        s.accept(o.id)
        s.arrive(o.id)
        XCTAssertEqual(s.order(o.id)?.status, .arrived)
        XCTAssertTrue(s.conversations(for: .customer).contains { $0.previewKey == "msg_driver_arrived" })
        s.startTrip(o.id)
        s.completeTrip(o.id)
        let before = s.meDriver.ratingCount
        s.rate(o.id, stars: 4, tags: [.clean], comment: " nice ")
        XCTAssertEqual(s.review(of: o.id)?.stars, 4)
        XCTAssertEqual(s.review(of: o.id)?.comment, "nice")
        XCTAssertEqual(s.meDriver.ratingCount, before + 1)
        s.rate(o.id, stars: 1, tags: [], comment: "")
        XCTAssertEqual(s.review(of: o.id)?.stars, 4)
        XCTAssertTrue(s.reviewsFor(s.meDriver.id).contains { $0.orderID == o.id })
    }

    func testCannotRateUnfinishedTrip() {
        s.rate(s.orders[2].id, stars: 5, tags: [], comment: "")
        XCTAssertNil(s.review(of: s.orders[2].id))
    }

    func testCancelWithReasonNotifiesOtherParties() {
        let o = s.orders[2]
        s.cancel(o.id, reason: .wrongDetails, by: .customer)
        XCTAssertEqual(s.order(o.id)?.status, .cancelled)
        XCTAssertEqual(s.order(o.id)?.cancelReason, .wrongDetails)
        s.activate(.driver, id: o.driverID!)
        XCTAssertTrue(s.conversations(for: .driver).contains { $0.previewKey == "msg_order_cancelled" && $0.previewArg == o.id })
        s.cancel(o.id, reason: .other)
        XCTAssertEqual(s.order(o.id)?.cancelReason, .wrongDetails)
    }

    func testReassignKeepsStatus() {
        let o = s.orders[2]
        s.assign(o.id, to: s.drivers[2].id)
        XCTAssertEqual(s.order(o.id)?.driverID, s.drivers[2].id)
        XCTAssertEqual(s.order(o.id)?.status, .accepted)
    }

    func testAnnouncementsReachTheirAudience() {
        s.publish(title: "Title", body: "Body", audience: .driver)
        XCTAssertTrue(s.conversations(for: .driver).contains { $0.title == "Title" && $0.previewText == "Body" })
        XCTAssertFalse(s.conversations(for: .customer).contains { $0.title == "Title" })
        s.publish(title: "All", body: "Everyone", audience: nil)
        for r in [Role.customer, .driver, .company] {
            XCTAssertTrue(s.conversations(for: r).contains { $0.title == "All" })
        }
        s.publish(title: " ", body: "x", audience: nil)
        XCTAssertEqual(s.notices.filter { $0.title != nil }.count, 4)
    }

    func testUnreadClearsWhenOpened() {
        let before = s.unreadCount(.customer)
        XCTAssertGreaterThan(before, 0)
        let first = s.conversations(for: .customer).first { $0.unread > 0 }!
        s.markRead(first.id)
        XCTAssertEqual(s.unreadCount(.customer), before - first.unread)
    }

    func testPlacesBankAndWithdraw() {
        XCTAssertEqual(s.myPlaces.count, 2)
        s.addPlace(.home, label: "", address: "New Home Address")
        XCTAssertEqual(s.myPlaces.count, 2)
        XCTAssertEqual(s.myPlaces.first { $0.kind == .home }?.address, "New Home Address")
        s.addPlace(.other, label: "Gym", address: "Somewhere")
        XCTAssertEqual(s.myPlaces.count, 3)
        s.removePlace(s.myPlaces.last!.id)
        XCTAssertEqual(s.myPlaces.count, 2)

        let a = s.addBankAccount(bank: "CIMB", number: "1234 5678 9012")
        XCTAssertEqual(a.last4, "9012")
        s.withdraw(100, to: a)
        XCTAssertEqual(s.transactions.first?.note, "CIMB •••• 9012")
    }

    func testChartsHaveSevenDays() {
        let e = s.dailyEarnings(7)
        XCTAssertEqual(e.count, 7)
        XCTAssertGreaterThan(e.reduce(0, +), 0)
        XCTAssertEqual(s.companyDailyRevenue(7).count, 7)
    }

    func testResetClearsNewState() {
        s.registerCustomer(phone: "12-999 8888", name: "X", email: "")
        s.publish(title: "T", body: "B", audience: nil)
        s.addBankAccount(bank: "RHB", number: "11112222")
        s.resetDemo()
        XCTAssertNil(s.findAccount(phone: "12-999 8888"))
        XCTAssertTrue(s.notices.isEmpty)
        XCTAssertEqual(s.myBankAccounts.count, 1)
        XCTAssertEqual(s.me.id, s.customers[0].id)
    }
}
