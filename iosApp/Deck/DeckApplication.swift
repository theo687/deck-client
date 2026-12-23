import Shared
import SwiftUI

@main
struct DeckApplication: App {
    var body: some Scene {
        WindowGroup {
            // Compose kümmert sich selbst um sichere Bereiche und Tastatur.
            RootView().ignoresSafeArea()
        }
    }
}

private struct RootView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> RootViewController { RootViewController() }
    func updateUIViewController(_ controller: RootViewController, context: Context) {}
}

/// Eine App-weite Instanz der gemeinsamen Logik samt Swift-Diensten.
enum AppServices {
    static let host = DeckHost()
    static let shared: DeckIos = {
        let support = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        try? FileManager.default.createDirectory(at: support, withIntermediateDirectories: true)
        return DeckIos(
            host: host,
            credentials: KeychainCredentials(),
            settingsStore: DefaultsStore(prefix: "settings."),
            metaStore: DefaultsStore(prefix: "meta."),
            databasePath: support.appendingPathComponent("deck.db").path
        )
    }()
}
