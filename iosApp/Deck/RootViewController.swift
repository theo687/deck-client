import Shared
import UIKit

/// Bettet die Compose-Oberfläche ein, steuert die Statusleiste und die Zurück-Wischgeste.
final class RootViewController: UIViewController {
    private var darkStatusBarIcons = false

    override var preferredStatusBarStyle: UIStatusBarStyle { darkStatusBarIcons ? .darkContent : .lightContent }

    override func viewDidLoad() {
        super.viewDidLoad()
        AppServices.host.root = self
        let compose = AppServices.shared.viewController()
        addChild(compose)
        compose.view.frame = view.bounds
        compose.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(compose.view)
        compose.didMove(toParent: self)

        let swipe = UIScreenEdgePanGestureRecognizer(target: self, action: #selector(swipedBack))
        swipe.edges = .left
        view.addGestureRecognizer(swipe)
    }

    func setDarkStatusBarIcons(_ dark: Bool) {
        guard dark != darkStatusBarIcons else { return }
        darkStatusBarIcons = dark
        setNeedsStatusBarAppearanceUpdate()
    }

    @objc private func swipedBack(_ gesture: UIScreenEdgePanGestureRecognizer) {
        if gesture.state == .ended { AppServices.shared.back() }
    }
}
