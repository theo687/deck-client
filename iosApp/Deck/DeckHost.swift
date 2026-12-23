import QuickLook
import SafariServices
import Shared
import UIKit

/// Apple-Frameworks für die gemeinsame App. Aufrufe kommen aus Kotlin auf dem Hauptthread.
final class DeckHost: NSObject, IosHost, QLPreviewControllerDataSource {
    weak var root: RootViewController?
    private var previewURL: URL?

    private var topController: UIViewController? {
        var top: UIViewController? = root
        while let next = top?.presentedViewController, !next.isBeingDismissed { top = next }
        return top
    }

    func openUrl(url: String) {
        guard let target = URL(string: url) else { return }
        if target.scheme == "https" || target.scheme == "http" {
            topController?.present(SFSafariViewController(url: target), animated: true)
        } else {
            UIApplication.shared.open(target)
        }
    }

    func closeBrowser() {
        if let browser = topController as? SFSafariViewController {
            browser.dismiss(animated: true)
        }
    }

    func attachmentDirectory() -> String {
        let dir = FileManager.default.temporaryDirectory.appendingPathComponent("attachments", isDirectory: true)
        try? FileManager.default.removeItem(at: dir)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir.path
    }

    func previewFile(path: String) {
        previewURL = URL(fileURLWithPath: path)
        let preview = QLPreviewController()
        preview.dataSource = self
        topController?.present(preview, animated: true)
    }

    func setDarkStatusBarIcons(dark: Bool) {
        root?.setDarkStatusBarIcons(dark)
    }

    func numberOfPreviewItems(in controller: QLPreviewController) -> Int { previewURL == nil ? 0 : 1 }

    func previewController(_ controller: QLPreviewController, previewItemAt index: Int) -> QLPreviewItem {
        previewURL! as NSURL
    }
}
