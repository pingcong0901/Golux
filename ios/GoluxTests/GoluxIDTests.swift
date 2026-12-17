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
