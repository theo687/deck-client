import Shared
import SwiftUI

@main
struct DeckApplication: App {
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            // Compose kümmert sich selbst um sichere Bereiche und Tastatur.
            RootView().ignoresSafeArea()
        }
        .onChange(of: scenePhase) { phase in
            if phase == .background { AppServices.host.submitRefresh() }
        }
        .backgroundTask(.appRefresh(DeckHost.refreshTask)) {
            await backgroundRefresh()
        }
    }
}

@MainActor
private final class Cancellation {
    var action: (() -> Void)?
}

@MainActor
private func backgroundRefresh() async {
    let cancellation = Cancellation()
    await withTaskCancellationHandler {
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            cancellation.action = AppServices.shared.backgroundRefresh { _ in continuation.resume() }
        }
    } onCancel: {
        Task { @MainActor in cancellation.action?() }
    }
}
