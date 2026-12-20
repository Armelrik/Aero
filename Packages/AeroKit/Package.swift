// swift-tools-version: 6.2
import PackageDescription

/// AeroKit : cœur métier d'AERO Files, sans dépendance UI.
/// Modèles de fichiers, navigation, opérations, analyse du stockage.
let package = Package(
    name: "AeroKit",
    defaultLocalization: "fr",
    platforms: [.iOS(.v26), .macOS(.v26)],
    products: [
        .library(name: "AeroKit", targets: ["AeroKit"])
    ],
    targets: [
        .target(name: "AeroKit"),
        .testTarget(name: "AeroKitTests", dependencies: ["AeroKit"])
    ]
)
