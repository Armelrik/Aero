import SwiftUI
import QuickLook
import AeroKit

/// URL identifiable pour les présentations `sheet(item:)`.
struct PresentedURL: Identifiable, Hashable {
    let url: URL
    var id: URL { url }
}

/// Ouvre un fichier avec le bon composant : lecteur PDF AERO, contenu d'archive, ou Quick Look (§7).
struct FilePresenterModifier: ViewModifier {
    @Binding var url: URL?
    let siblings: [URL]

    @State private var quickLookURL: URL?
    @State private var pdf: PresentedURL?
    @State private var archive: PresentedURL?

    func body(content: Content) -> some View {
        content
            .onChange(of: url) { _, newValue in
                guard let newValue else { return }
                route(newValue)
                url = nil
            }
            .quickLookPreview($quickLookURL, in: siblings.filter { !Self.isPDF($0) && !ArchiveService.isSupportedArchive($0) })
            .fullScreenCover(item: $pdf) { presented in
                PDFReaderView(url: presented.url)
            }
            .sheet(item: $archive) { presented in
                ArchiveContentsView(url: presented.url)
            }
    }

    private func route(_ url: URL) {
        if Self.isPDF(url) {
            pdf = PresentedURL(url: url)
        } else if ArchiveService.isSupportedArchive(url) {
            archive = PresentedURL(url: url)
        } else {
            quickLookURL = url
        }
    }

    static func isPDF(_ url: URL) -> Bool { url.pathExtension.lowercased() == "pdf" }
}

extension View {
    /// Remplace `quickLookPreview` : route PDF et archives vers les vues AERO dédiées.
    func filePresenter(_ url: Binding<URL?>, in siblings: [URL]) -> some View {
        modifier(FilePresenterModifier(url: url, siblings: siblings))
    }
}
