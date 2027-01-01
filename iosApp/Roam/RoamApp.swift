import Shared
import SwiftUI

@main
struct RoamApp: App {
    var body: some Scene {
        WindowGroup {
            RoamView().ignoresSafeArea()
        }
    }
}

private struct RoamView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
