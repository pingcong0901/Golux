import XCTest
@testable import Golux

final class GoluxIDTests: XCTestCase {
    func testFormatAndPrefix() throws {
        for kind in GoluxID.Kind.allCases {
            let id = GoluxID.generate(kind)
            XCTAssertNotNil(id.range(of: "^\(kind.rawValue)-[0-9A-HJKMNP-TV-Z]{11}$", options: .regularExpression), id)
            XCTAssertTrue(GoluxID.isValid(id))
            XCTAssertEqual(GoluxID.kind(of: id), kind)
        }
    }

    func testUniqueUnderBurst() {
        let now = Date(timeIntervalSince1970: 1_800_000_000)
        let ids = (0..<20_000).map { _ in GoluxID.generate(.order, now: now) }
        XCTAssertEqual(Set(ids).count, ids.count)
    }

    func testDetectsTyposAndNormalizes() {
        let id = GoluxID.generate(.driver)
        let typo = String(id.dropLast()) + (id.last == "A" ? "B" : "A")
        XCTAssertFalse(GoluxID.isValid(typo))
        XCTAssertTrue(GoluxID.isValid(id.lowercased()))
        XCTAssertFalse(GoluxID.isValid("XYZ-0000000000"))
    }

    /// Same input must give the same body/check char as Android (GoluxIdTest.kt shares this vector).
    func testCrossPlatformVector() {
        XCTAssertTrue(GoluxID.isValid(CrossPlatform.sampleID))
    }
}

enum CrossPlatform {
    /// Generated on Android; must validate on iOS too.
    static let sampleID = "ORD-01XAK40C1SG"
}

/// Demo-data rules from GOLUX-DEMO-001 (same checks as Android GoluxStoreTest.kt).
final class GoluxDemoStoreTests: XCTestCase {
    private let s = GoluxStore.shared

    override func setUp() { s.resetDemo() }
    override func tearDown() { s.resetDemo() }

    func testDemoIDsMatchAndroid() {
        XCTAssertEqual(GoluxID.demo(.order, 1), "ORD-00Y2CW0001H")
        XCTAssertEqual(GoluxID.demo(.driver, 1), "DRV-00Y2CW0001S")
        XCTAssertEqual(s.meDriver.id, "DRV-00Y2CW0001S")
    }

    func testDemoDataIsValidAndStable() {
        let ids = s.customers.map(\.id) + s.drivers.map(\.id) + s.companies.map(\.id) + s.orders.map(\.id) + [s.admin.id]
        ids.forEach { XCTAssertTrue(GoluxID.isValid($0), $0) }
        XCTAssertEqual(Set(ids).count, ids.count)
        let phones = s.drivers.map(\.phone)
        s.resetDemo()
        XCTAssertEqual(ids, s.customers.map(\.id) + s.drivers.map(\.id) + s.companies.map(\.id) + s.orders.map(\.id) + [s.admin.id])
        XCTAssertEqual(phones, s.drivers.map(\.phone))
    }

    func testBookingFlowsThroughAllRoles() {
        let balance = s.balance
        let fare = s.fare(.airport, attraction: nil, vehicle: .mpv, passengers: 4)
        let o = s.book(.airport, pickup: " KLIA2 ", dropoff: "Four Seasons Hotel Kuala Lumpur", time: Date(),
                       passengers: 4, price: fare.total, vehicle: .mpv, payment: .card)
        XCTAssertEqual(o.pickup, "KLIA2")
        XCTAssertTrue(s.customerOrders.contains { $0.id == o.id })
        XCTAssertTrue(s.companyOrders.contains { $0.id == o.id && $0.status == .pending })
        XCTAssertTrue(s.driverRequests.contains { $0.id == o.id })

        s.assign(o.id, to: s.meDriver.id)
        XCTAssertEqual(s.order(o.id)?.status, .accepted)
        XCTAssertTrue(s.driverOrders.contains { $0.id == o.id })
        s.startTrip(o.id)
        XCTAssertTrue(s.meDriver.onTrip)
        s.completeTrip(o.id)
        XCTAssertFalse(s.meDriver.onTrip)
        XCTAssertEqual(s.order(o.id)?.status, .completed)
        XCTAssertEqual(s.balance, balance + GoluxStore.driverShare(fare.total), accuracy: 0.001)
        s.completeTrip(o.id)
        XCTAssertEqual(s.balance, balance + GoluxStore.driverShare(fare.total), accuracy: 0.001)
    }

    func testWithdrawAndReset() {
        let initial = s.balance
        s.withdraw(initial)
        XCTAssertEqual(s.balance, 0, accuracy: 0.001)
        s.driverOnline = false
        s.resetDemo()
        XCTAssertEqual(s.balance, initial, accuracy: 0.001)
        XCTAssertTrue(s.driverOnline)
        XCTAssertEqual(s.orders.count, 10)
    }

    func testFare() {
        XCTAssertEqual(s.fare(.airport, attraction: nil, vehicle: .sedan, passengers: 2).total, 148, accuracy: 0.001)
        let mpv = s.fare(.airport, attraction: nil, vehicle: .mpv, passengers: 2).total
        XCTAssertEqual(s.fare(.airport, attraction: nil, vehicle: .mpv, passengers: 5).total, mpv + 60, accuracy: 0.001)
    }
}
