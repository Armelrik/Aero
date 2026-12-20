import Foundation

/// Identité de l'app affichée au démarrage et dans les Réglages.
enum AppInfo {
    static let publisher = "Meltech-France"

    static var version: String {
        Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "—"
    }

    /// Numéro de build (CFBundleVersion), incrémenté automatiquement par la CI.
    static var build: String {
        Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "—"
    }

    static var versionLine: String { "Version \(version) (build \(build))" }
}
