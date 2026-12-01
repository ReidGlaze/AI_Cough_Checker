#if DEBUG
import SwiftUI
import AVFoundation

/// Debug builds only: shows one screen with sample data so translations can be
/// checked in the simulator without a recording or the backend.
/// Launch with `-l10nScreen <name>`; optional `-l10nType`, `-l10nSeverity`,
/// `-l10nUrgency` pick the sample result's values. Not compiled into release.
enum DebugL10nScreen {
    static var requested: String? {
        UserDefaults.standard.string(forKey: "l10nScreen")
    }

    static var sampleResult: CoughAnalysisResult {
        let defaults = UserDefaults.standard
        return CoughAnalysisResult(
            analysisId: "debug-sample",
            timestamp: 1_758_067_200_000,
            coughType: defaults.string(forKey: "l10nType") ?? "dry",
            severity: defaults.string(forKey: "l10nSeverity") ?? "moderate",
            characteristics: ["Short bursts", "Non-productive", "Tickly"],
            potentialCauses: [
                PotentialCause(condition: "Common cold", likelihood: "high", description: "Dry coughs often appear with viral upper respiratory infections."),
                PotentialCause(condition: "Allergies", likelihood: "medium", description: "Irritants such as dust or pollen may trigger a dry cough."),
                PotentialCause(condition: "Acid reflux", likelihood: "low", description: "Reflux can sometimes irritate the throat.")
            ],
            managementApproaches: ["Staying hydrated", "Resting your voice", "Using a humidifier"],
            urgency: defaults.string(forKey: "l10nUrgency") ?? "routine",
            confidence: 0.85,
            soundPattern: "Short, repetitive",
            frequency: "3 coughs",
            duration: "4.2 seconds",
            additionalNotes: ["Recording quality was good.", "Consider tracking how the cough changes over a few days."]
        )
    }

    private static func sample(type: String, severity: String, confidence: Double) -> CoughAnalysisResult {
        CoughAnalysisResult(
            analysisId: UUID().uuidString, timestamp: 1_758_067_200_000, coughType: type, severity: severity,
            characteristics: [], potentialCauses: [], managementApproaches: [], urgency: "routine",
            confidence: confidence, soundPattern: "", frequency: "", duration: "4.2 seconds", additionalNotes: []
        )
    }

    @ViewBuilder
    static var requestedView: some View {
        if let screen = requested {
            ZStack {
                switch screen {
                case "about":
                    onboarding { ModernAboutView(currentPage: .constant(1)) }
                case "how":
                    onboarding { ModernHowItWorksView(currentPage: .constant(2)) }
                case "privacy":
                    onboarding { ModernPrivacyView(currentPage: .constant(3)) }
                case "start":
                    onboarding { ModernGetStartedView(authManager: AuthenticationManager(), hasCompletedOnboarding: .constant(false)) }
                case "result":
                    CoughAnalysisResultView(result: sampleResult, isPresented: .constant(true))
                case "history":
                    DebugHistoryList(analyses: [
                        sample(type: "dry", severity: "mild", confidence: 0.85),
                        sample(type: "wet", severity: "moderate", confidence: 0.7),
                        sample(type: "productive", severity: "severe", confidence: 0.9),
                        sample(type: "barking", severity: "unknown", confidence: 0.6),
                        sample(type: "whooping", severity: "moderate", confidence: 0.55),
                        sample(type: "unknown", severity: "mild", confidence: 0.5),
                        sample(type: "newvalue", severity: "newvalue", confidence: 0.5)
                    ])
                case "historyEmpty":
                    HistoryInfoView(isPresented: .constant(true))
                case "info":
                    background
                    InfoTabView()
                case "report":
                    ReportContentSheet(isPresented: .constant(true), reportText: .constant(""), showConfirmation: .constant(false), analysisId: "debug-sample", analysisData: [:])
                case "resultSheet":
                    // As presented after an analysis on the main screen.
                    background.sheet(isPresented: .constant(true)) {
                        CoughAnalysisResultView(result: sampleResult, isPresented: .constant(true))
                    }
                case "historyResultSheet":
                    // As presented when a history row is tapped.
                    background.sheet(isPresented: .constant(true)) {
                        NavigationView {
                            CoughAnalysisResultView(result: sampleResult, isPresented: .constant(true))
                        }
                    }
                case "reportSheet":
                    background.sheet(isPresented: .constant(true)) {
                        ReportContentSheet(isPresented: .constant(true), reportText: .constant(""), showConfirmation: .constant(false), analysisId: "debug-sample", analysisData: [:])
                    }
                case "infoSheet":
                    background.sheet(isPresented: .constant(true)) {
                        HistoryInfoView(isPresented: .constant(true))
                    }
                case "recording":
                    background
                    Text(AppLanguage.recordingLabel(seconds: 3.5))
                        .font(.headline)
                        .foregroundColor(.white)
                        .frame(width: 200, height: 200)
                case "mic":
                    background
                        .onAppear {
                            if #available(iOS 17.0, *) {
                                AVAudioApplication.requestRecordPermission { _ in }
                            }
                        }
                default:
                    EmptyView()
                }
            }
            .preferredColorScheme(.dark)
            .modifier(DebugScrolledDown(offset: CGFloat(UserDefaults.standard.double(forKey: "l10nOffset"))))
        }
    }

    private static var background: some View {
        LinearGradient(
            colors: [Color(red: 0.05, green: 0.1, blue: 0.2), Color(red: 0.1, green: 0.15, blue: 0.25)],
            startPoint: .top, endPoint: .bottom
        )
        .ignoresSafeArea()
    }

    private static func onboarding<Content: View>(@ViewBuilder _ content: () -> Content) -> some View {
        ZStack {
            AnimatedGradientBackground()
            content()
        }
    }
}

/// `-l10nOffset <points>` lays the screen out tall and shifts it up, to see
/// the lower part of a scrolling screen in a screenshot.
private struct DebugScrolledDown: ViewModifier {
    let offset: CGFloat

    func body(content: Content) -> some View {
        if offset > 0 {
            Color(red: 0.05, green: 0.1, blue: 0.2)
                .ignoresSafeArea()
                .overlay(alignment: .top) {
                    content
                        .frame(height: 2600, alignment: .top)
                        .offset(y: -offset)
                }
        } else {
            content
        }
    }
}

/// Same layout as the list in `HistoryTabView`, with sample rows and the
/// count line repeated for several numbers to check plural forms.
private struct DebugHistoryList: View {
    let analyses: [CoughAnalysisResult]

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [Color(red: 0.05, green: 0.1, blue: 0.2), Color(red: 0.1, green: 0.15, blue: 0.25)],
                startPoint: .top, endPoint: .bottom
            )
            .ignoresSafeArea()

            List {
                ForEach(analyses) { analysis in
                    HistoryItemCard(analysis: analysis)
                        .listRowBackground(Color.clear)
                        .listRowSeparator(.hidden)
                        .listRowInsets(EdgeInsets(top: 5, leading: 16, bottom: 5, trailing: 16))
                }

                ForEach([1, 2, 5, 21], id: \.self) { count in
                    HStack {
                        Spacer()
                        Text("\(count) analyses recorded")
                            .font(.caption)
                            .foregroundColor(.white.opacity(0.5))
                        Spacer()
                    }
                    .listRowBackground(Color.clear)
                    .listRowSeparator(.hidden)
                }
            }
            .listStyle(.plain)
            .scrollContentBackground(.hidden)
        }
    }
}
#endif
