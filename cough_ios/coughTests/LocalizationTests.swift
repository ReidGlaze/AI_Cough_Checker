import XCTest
@testable import cough

/// These run with the app in English: the text must be exactly what the app
/// showed before localization (`raw.capitalized`, or the raw value in brackets).
final class LocalizationTests: XCTestCase {
    func testEnglishCoughTypeTextIsUnchanged() {
        for raw in ["dry", "wet", "productive", "barking", "whooping", "unknown", "none", "somethingNew", "two words"] {
            XCTAssertEqual(CoughDisplay.coughType(raw), raw.capitalized)
        }
    }

    func testEnglishSeverityTextIsUnchanged() {
        for raw in ["mild", "moderate", "severe", "unknown", "none", "extreme"] {
            XCTAssertEqual(CoughDisplay.severity(raw), raw.capitalized)
        }
    }

    func testEnglishUrgencyTextIsUnchanged() {
        for raw in ["routine", "soon", "urgent", "none", "immediate"] {
            XCTAssertEqual(CoughDisplay.urgency(raw), raw.capitalized)
        }
    }

    func testEnglishLikelihoodTextIsUnchanged() {
        for raw in ["low", "medium", "high", "very high", "High"] {
            XCTAssertEqual(CoughDisplay.likelihood(raw), raw)
            XCTAssertEqual(CoughDisplay.likelihoodCapitalized(raw), raw.capitalized)
        }
    }

    func testEnglishRecordingLabelIsUnchanged() {
        XCTAssertEqual(AppLanguage.recordingLabel(seconds: 3.54), String(format: "Recording... %.1fs", 3.54))
        XCTAssertEqual(AppLanguage.recordingLabel(seconds: 3.54), "Recording... 3.5s")
    }

    func testNoLanguageIsSentForEnglish() {
        XCTAssertNil(AppLanguage.aiLanguageCode(forLocalization: "en"))
        XCTAssertNil(AppLanguage.aiLanguageCode(forLocalization: "en-GB"))
        XCTAssertNil(AppLanguage.aiLanguageCode(forLocalization: "Base"))
        XCTAssertNil(AppLanguage.aiLanguageCode(forLocalization: "fr"))
        XCTAssertNil(AppLanguage.aiLanguageCode(forLocalization: nil))
        XCTAssertNil(AppLanguage.aiLanguageCode)
    }

    func testLanguageCodeForEachTranslation() {
        XCTAssertEqual(AppLanguage.aiLanguageCode(forLocalization: "es"), "es")
        XCTAssertEqual(AppLanguage.aiLanguageCode(forLocalization: "es-MX"), "es")
        XCTAssertEqual(AppLanguage.aiLanguageCode(forLocalization: "pt-BR"), "pt")
        XCTAssertEqual(AppLanguage.aiLanguageCode(forLocalization: "pt_BR"), "pt")
        XCTAssertEqual(AppLanguage.aiLanguageCode(forLocalization: "vi"), "vi")
        XCTAssertEqual(AppLanguage.aiLanguageCode(forLocalization: "ru"), "ru")
        XCTAssertEqual(AppLanguage.aiLanguageCode(forLocalization: "hi"), "hi")
        XCTAssertEqual(AppLanguage.aiLanguageCode(forLocalization: "hi-IN"), "hi")
    }

    /// Every key in the catalog is translated into every added language.
    func testCatalogIsFullyTranslated() throws {
        let english = Bundle.main
        for language in ["es", "pt-BR", "vi", "ru", "hi"] {
            let path = try XCTUnwrap(english.path(forResource: language, ofType: "lproj"), "missing \(language).lproj")
            let bundle = try XCTUnwrap(Bundle(path: path))
            for key in ["Analysis Complete", "Medical Attention", "coughType.whooping", "urgency.soon", "Privacy Policy"] {
                let value = bundle.localizedString(forKey: key, value: "<missing>", table: nil)
                XCTAssertNotEqual(value, "<missing>", "\(language): \(key)")
                XCTAssertNotEqual(value, key, "\(language): \(key)")
            }
        }
    }
}
