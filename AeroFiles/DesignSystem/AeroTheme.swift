import SwiftUI
import AeroKit

/// Palette AERO : vert émeraude, vert forêt, vert citron, turquoise, bleu glacier (§2).
enum Aero {
    static let emerald = Color(red: 0.06, green: 0.66, blue: 0.43)
    static let forest = Color(red: 0.04, green: 0.30, blue: 0.22)
    static let lime = Color(red: 0.58, green: 0.89, blue: 0.27)
    static let turquoise = Color(red: 0.13, green: 0.77, blue: 0.80)
    static let glacier = Color(red: 0.58, green: 0.84, blue: 0.97)
    static let abyss = Color(red: 0.01, green: 0.12, blue: 0.14)

    /// Dégradé des boutons d'action principaux (« Libérer 5,8 Go »).
    static let primaryGradient = LinearGradient(
        colors: [lime, emerald], startPoint: .top, endPoint: .bottom
    )

    static func color(for category: FileCategory) -> Color {
        switch category {
        case .documents: Color(red: 0.25, green: 0.56, blue: 0.98)
        case .images: Color(red: 0.36, green: 0.80, blue: 0.33)
        case .videos: Color(red: 0.55, green: 0.38, blue: 0.95)
        case .audio: Color(red: 0.93, green: 0.33, blue: 0.62)
        case .archives: Color(red: 0.98, green: 0.72, blue: 0.20)
        case .development: Color(red: 0.36, green: 0.42, blue: 0.95)
        case .others: Color(white: 0.62)
        }
    }

    /// Couleur d'icône selon l'extension (PDF rouge, tableur vert…).
    static func color(forExtension ext: String) -> Color {
        switch ext {
        case "pdf": Color(red: 0.90, green: 0.22, blue: 0.20)
        case "xls", "xlsx", "numbers", "csv": Color(red: 0.13, green: 0.60, blue: 0.30)
        case "doc", "docx", "pages", "rtf": Color(red: 0.18, green: 0.42, blue: 0.86)
        case "ppt", "pptx", "key": Color(red: 0.93, green: 0.42, blue: 0.18)
        default: color(for: FileCategory(fileExtension: ext))
        }
    }
}
