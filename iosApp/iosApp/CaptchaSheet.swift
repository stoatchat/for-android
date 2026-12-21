import HCaptcha
import Shared
import SwiftUI
import UIKit

final class HCaptchaSolver: NSObject, CaptchaSolver {
    func solve(siteKey: String, onToken: @escaping (String) -> Void, onError: @escaping (String?) -> Void) {
        guard let presenter = UIApplication.shared.topViewController else {
            onError(nil)
            return
        }
        let sheet = UIHostingController(rootView: CaptchaSheet(siteKey: siteKey) { result in
            switch result {
            case .success(let token): onToken(token)
            case .failure(let error): onError(error.localizedDescription)
            case nil: onError(nil)
            }
        })
        // Stoat's always dark, same as the Android captcha
        sheet.overrideUserInterfaceStyle = .dark
        presenter.present(sheet, animated: true)
    }
}

/// Hands back the hCaptcha token, an error, or nil if it's cancelled.
private struct CaptchaSheet: View {
    let siteKey: String
    let onFinish: (Result<String, Error>?) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var host = CaptchaHostView()
    @State private var captcha: HCaptcha?

    var body: some View {
        NavigationStack {
            host
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color(.systemBackground))
                .navigationTitle(IosStrings.shared.captchaTitle)
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button(IosStrings.shared.cancel) { finish(nil) }
                    }
                }
                .task { run() }
        }
        .interactiveDismissDisabled()
    }

    private func run() {
        do {
            // Held in state so it isn't freed before the challenge finishes
            let captcha = try HCaptcha(
                apiKey: siteKey,
                baseURL: URL(string: "https://stoat.chat"),
                theme: "dark"
            )
            self.captcha = captcha
            captcha.configureWebView { [view = host.view] webView in
                webView.frame = view.bounds
                webView.autoresizingMask = [.flexibleWidth, .flexibleHeight]
                webView.backgroundColor = .clear
                webView.isOpaque = false
            }
            captcha.validate(on: host.view) { result in
                Task { @MainActor in
                    finish(Result { try result.dematerialize() })
                }
            }
        } catch {
            finish(.failure(error))
        }
    }

    private func finish(_ result: Result<String, Error>?) {
        onFinish(result)
        dismiss()
    }
}

private struct CaptchaHostView: UIViewRepresentable {
    let view = UIView()

    func makeUIView(context: Context) -> UIView {
        view.backgroundColor = .clear
        return view
    }

    func updateUIView(_ uiView: UIView, context: Context) {}
}

private extension UIApplication {
    var topViewController: UIViewController? {
        let window = connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .first(where: \.isKeyWindow)
        var top = window?.rootViewController
        while let presented = top?.presentedViewController {
            top = presented
        }
        return top
    }
}
