// swift-tools-version: 6.2
import PackageDescription

/// AeroKit : cœur métier d'AERO Files, sans dépendance UI.
/// Modèles de fichiers, navigation, opérations, archives, analyse du stockage.
let package = Package(
    name: "AeroKit",
    defaultLocalization: "fr",
    platforms: [.iOS(.v26), .macOS(.v26)],
    products: [
        .library(name: "AeroKit", targets: ["AeroKit"])
    ],
    dependencies: [
        // Création / extraction ZIP en Swift pur (licence MIT), protégée contre le « zip slip ».
        .package(url: "https://github.com/weichsel/ZIPFoundation.git", from: "0.9.19"),
        // Implémentation de l'API CryptoKit hors plateformes Apple (tests Linux uniquement).
        .package(url: "https://github.com/apple/swift-crypto.git", "3.0.0"..<"5.0.0")
    ],
    targets: [
        .target(name: "AeroKit", dependencies: [
            .product(name: "ZIPFoundation", package: "ZIPFoundation"),
            .product(name: "Crypto", package: "swift-crypto", condition: .when(platforms: [.linux]))
        ]),
        .testTarget(name: "AeroKitTests", dependencies: ["AeroKit"])
    ]
)
