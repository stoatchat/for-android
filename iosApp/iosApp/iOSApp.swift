import SwiftUI
import Shared

@main
struct iOSApp: App {
    @State private var deferBottomEdge = false
  
    init() {
        IosCaptcha.shared.solver = HCaptchaSolver()
    }

    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea()
                .defersSystemGestures(on: deferBottomEdge ? .bottom : [])
                .onAppear {
                    IosSystemGestures.shared.onDeferBottomEdgeChange = { deferBottomEdge = $0.boolValue }
                }
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
