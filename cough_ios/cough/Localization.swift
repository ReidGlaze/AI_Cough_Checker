import Foundation
import SwiftUI

/// Which language the app is showing, taken from the localization the system
/// actually picked for this bundle, so it always matches the UI.
enum AppLanguage {
    /// Language code sent to the backend with an analysis request so the
    /// AI's free text comes back in the UI language. `nil` when the UI is
    /// English: the request then stays exactly as it was before.
    static func aiLanguageCode(forLocalization localization: String?) -> String? {
        guard let localization = localization?.lowercased() else { return nil }
        let language = localization
            .split(whereSeparator: { $0 == "-" || $0 == "_" })
            .first
            .map(String.init) ?? localization
        switch language {
        case "es", "pt", "vi", "ru", "hi":
            return language
        default:
            return nil
        }
    }

    static var aiLanguageCode: String? {
        aiLanguageCode(forLocalization: Bundle.main.preferredLocalizations.first)
    }

    /// Recording label on the main button. English keeps its fixed "." decimal
    /// separator; the other languages use the phone's number format.
    static func recordingLabel(seconds: TimeInterval) -> String {
        let format = String(localized: "Recording... %.1fs")
        if aiLanguageCode == nil {
            return String(format: format, seconds)
        }
        return String(format: format, locale: Locale.current, seconds)
    }
}

/// Display text for the fixed values the backend returns in English
/// (`coughType`, `severity`, `urgency`, `likelihood`). The stored and compared
/// values stay English; only what is shown is localized. A value this app does
/// not know is shown as it was before localization.
enum CoughDisplay {
    static func coughType(_ raw: String) -> String {
        switch raw.lowercased() {
        case "dry": return String(localized: "coughType.dry", defaultValue: "Dry")
        case "wet": return String(localized: "coughType.wet", defaultValue: "Wet")
        case "productive": return String(localized: "coughType.productive", defaultValue: "Productive")
        case "barking": return String(localized: "coughType.barking", defaultValue: "Barking")
        case "whooping": return String(localized: "coughType.whooping", defaultValue: "Whooping")
        case "unknown": return String(localized: "coughType.unknown", defaultValue: "Unknown")
        case "none": return String(localized: "coughType.none", defaultValue: "None")
        default: return raw.capitalized
        }
    }

    static func severity(_ raw: String) -> String {
        switch raw.lowercased() {
        case "mild": return String(localized: "severity.mild", defaultValue: "Mild")
        case "moderate": return String(localized: "severity.moderate", defaultValue: "Moderate")
        case "severe": return String(localized: "severity.severe", defaultValue: "Severe")
        case "unknown": return String(localized: "severity.unknown", defaultValue: "Unknown")
        case "none": return String(localized: "severity.none", defaultValue: "None")
        default: return raw.capitalized
        }
    }

    static func urgency(_ raw: String) -> String {
        switch raw.lowercased() {
        case "routine": return String(localized: "urgency.routine", defaultValue: "Routine")
        case "soon": return String(localized: "urgency.soon", defaultValue: "Soon")
        case "urgent": return String(localized: "urgency.urgent", defaultValue: "Urgent")
        case "none": return String(localized: "urgency.none", defaultValue: "None")
        default: return raw.capitalized
        }
    }

    /// Lowercase form, shown in brackets after a potential cause.
    static func likelihood(_ raw: String) -> String {
        switch raw {
        case "low": return String(localized: "likelihood.low", defaultValue: "low")
        case "medium": return String(localized: "likelihood.medium", defaultValue: "medium")
        case "high": return String(localized: "likelihood.high", defaultValue: "high")
        default: return raw
        }
    }

    /// Form that starts a phrase ("Likelihood: Low").
    static func likelihoodCapitalized(_ raw: String) -> String {
        switch raw {
        case "low", "medium", "high":
            let text = likelihood(raw)
            return text.prefix(1).uppercased() + text.dropFirst()
        default:
            return raw.capitalized
        }
    }
}

extension View {
    /// Large screen titles: translations can be longer than the English, so
    /// in the other languages wrapped lines are centred and the text may
    /// shrink a little. English is returned untouched.
    @ViewBuilder
    func l10nTitle() -> some View {
        if AppLanguage.aiLanguageCode == nil {
            self
        } else {
            self
                .multilineTextAlignment(.center)
                .lineLimit(2)
                .minimumScaleFactor(0.7)
        }
    }

    /// Short values in fixed-size cards: a longer translation shrinks a
    /// little instead of being cut off. English is returned untouched.
    @ViewBuilder
    func l10nFit() -> some View {
        if AppLanguage.aiLanguageCode == nil {
            self
        } else {
            self
                .lineLimit(1)
                .minimumScaleFactor(0.7)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    /// Lets a longer translation wrap onto more lines instead of being cut
    /// off with "…". English is returned untouched.
    @ViewBuilder
    func l10nWrap() -> some View {
        if AppLanguage.aiLanguageCode == nil {
            self
        } else {
            self.fixedSize(horizontal: false, vertical: true)
        }
    }
}
