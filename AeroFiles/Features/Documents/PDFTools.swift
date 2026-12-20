import Foundation
import PDFKit
import AeroKit

enum PDFToolsError: LocalizedError {
    case unreadable(String)
    case writeFailed
    case noPages

    var errorDescription: String? {
        switch self {
        case .unreadable(let name): "Le PDF « \(name) » ne peut pas être lu (protégé ou endommagé)."
        case .writeFailed: "Le nouveau PDF n'a pas pu être enregistré."
        case .noPages: "Aucune page sélectionnée."
        }
    }
}

/// Opérations PDF fiables avec PDFKit : fusion et extraction de pages (§7).
@MainActor
enum PDFTools {
    /// Fusionne plusieurs PDF, dans l'ordre donné, en « Fusion.pdf ».
    @discardableResult
    static func merge(_ urls: [URL], into folder: URL) throws -> URL {
        let merged = PDFDocument()
        for url in urls {
            guard let document = PDFDocument(url: url), !document.isLocked else {
                throw PDFToolsError.unreadable(url.lastPathComponent)
            }
            for index in 0..<document.pageCount {
                if let page = document.page(at: index)?.copy() as? PDFPage {
                    merged.insert(page, at: merged.pageCount)
                }
            }
        }
        let destination = ConflictNaming.uniqueURL(for: folder.appendingPathComponent("Fusion.pdf"))
        guard merged.write(to: destination) else { throw PDFToolsError.writeFailed }
        return destination
    }

    /// Extrait des pages (indices à partir de 0) dans un nouveau PDF à côté de l'original.
    @discardableResult
    static func extractPages(_ pages: ClosedRange<Int>, from url: URL) throws -> URL {
        guard let document = PDFDocument(url: url), !document.isLocked else {
            throw PDFToolsError.unreadable(url.lastPathComponent)
        }
        let range = pages.clamped(to: 0...max(0, document.pageCount - 1))
        guard document.pageCount > 0 else { throw PDFToolsError.noPages }
        let output = PDFDocument()
        for index in range {
            if let page = document.page(at: index)?.copy() as? PDFPage {
                output.insert(page, at: output.pageCount)
            }
        }
        let stem = url.deletingPathExtension().lastPathComponent
        let label = range.count == 1 ? "page \(range.lowerBound + 1)" : "pages \(range.lowerBound + 1)-\(range.upperBound + 1)"
        let destination = ConflictNaming.uniqueURL(
            for: url.deletingLastPathComponent().appendingPathComponent("\(stem) (\(label)).pdf")
        )
        guard output.write(to: destination) else { throw PDFToolsError.writeFailed }
        return destination
    }
}
