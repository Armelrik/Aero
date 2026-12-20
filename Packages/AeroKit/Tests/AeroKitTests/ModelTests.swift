import Foundation
import Testing
@testable import AeroKit

@Suite("Catégories, tri et filtres")
struct ModelTests {
    @Test("Les extensions sont classées sans tenir compte de la casse", arguments: [
        ("PDF", FileCategory.documents), ("heic", .images), ("MOV", .videos),
        ("m4a", .audio), ("zip", .archives), ("swift", .development), ("xyz", .others)
    ])
    func categoryLookup(ext: String, expected: FileCategory) {
        #expect(FileCategory(fileExtension: ext) == expected)
    }

    @Test func sortFoldersFirstThenNaturalName() {
        let base = URL(fileURLWithPath: "/tmp")
        let items = [
            FileItem(url: base.appendingPathComponent("Fichier 10.txt"), isDirectory: false, size: 1),
            FileItem(url: base.appendingPathComponent("Fichier 2.txt"), isDirectory: false, size: 1),
            FileItem(url: base.appendingPathComponent("Zeta"), isDirectory: true),
        ]
        let sorted = SortOptions().sorted(items).map(\.name)
        #expect(sorted == ["Zeta", "Fichier 2.txt", "Fichier 10.txt"])
    }

    @Test func sortBySizeDescending() {
        let base = URL(fileURLWithPath: "/tmp")
        let items = [
            FileItem(url: base.appendingPathComponent("a"), isDirectory: false, size: 10),
            FileItem(url: base.appendingPathComponent("b"), isDirectory: false, size: 300),
            FileItem(url: base.appendingPathComponent("c"), isDirectory: false, size: 20),
        ]
        let options = SortOptions(field: .size, ascending: false)
        #expect(options.sorted(items).map(\.name) == ["b", "c", "a"])
    }

    @Test func filterCombinesCriteria() {
        let base = URL(fileURLWithPath: "/tmp")
        let bigPDF = FileItem(url: base.appendingPathComponent("Contrat.pdf"), isDirectory: false, size: 20_000_000)
        let smallPDF = FileItem(url: base.appendingPathComponent("Note.pdf"), isDirectory: false, size: 1_000)
        let image = FileItem(url: base.appendingPathComponent("Photo.jpg"), isDirectory: false, size: 30_000_000)
        let hidden = FileItem(url: base.appendingPathComponent(".cache"), isDirectory: false, size: 1, isHidden: true)

        let filter = FileFilter(extensions: ["PDF"], minSize: 10_000_000)
        #expect(filter.matches(bigPDF))
        #expect(!filter.matches(smallPDF))
        #expect(!filter.matches(image))
        #expect(!FileFilter.none.matches(hidden))

        let byName = FileFilter(nameQuery: "contrat")
        #expect(byName.matches(bigPDF))
        #expect(!byName.matches(smallPDF))
    }
}

@Suite("Historique de navigation")
struct NavigationHistoryTests {
    let root = URL(fileURLWithPath: "/Root", isDirectory: true)

    @Test func backForwardAndBreadcrumb() {
        var history = NavigationHistory(root: root)
        let projets = root.appendingPathComponent("Documents/Projets", isDirectory: true)
        history.navigate(to: root.appendingPathComponent("Documents", isDirectory: true))
        history.navigate(to: projets)

        #expect(history.breadcrumb(rootTitle: "iPhone").map(\.title) == ["iPhone", "Documents", "Projets"])
        #expect(history.canGoBack)

        history.goBack()
        #expect(history.current.lastPathComponent == "Documents")
        #expect(history.canGoForward)

        history.goForward()
        #expect(history.current == projets.standardizedFileURL)

        history.goUp()
        history.goUp()
        #expect(!history.canGoUp)
        history.goUp()
        #expect(history.current == root.standardizedFileURL)
    }

    @Test func navigatingClearsForwardStack() {
        var history = NavigationHistory(root: root)
        history.navigate(to: root.appendingPathComponent("A"))
        history.goBack()
        history.navigate(to: root.appendingPathComponent("B"))
        #expect(!history.canGoForward)
    }
}

@Suite("Noms sans collision")
struct ConflictNamingTests {
    @Test func numberedAndCopySuffixes() {
        let existing: Set<String> = ["/d/Rapport.pdf", "/d/Rapport 2.pdf", "/d/Rapport copie.pdf"]
        let exists: (URL) -> Bool = { existing.contains($0.path) }
        let proposed = URL(fileURLWithPath: "/d/Rapport.pdf")

        #expect(ConflictNaming.uniqueURL(for: proposed, suffixStyle: .number, exists: exists).lastPathComponent == "Rapport 3.pdf")
        #expect(ConflictNaming.uniqueURL(for: proposed, suffixStyle: .copy, exists: exists).lastPathComponent == "Rapport copie 2.pdf")
        #expect(ConflictNaming.uniqueURL(for: URL(fileURLWithPath: "/d/Neuf.txt"), exists: exists).lastPathComponent == "Neuf.txt")
    }

    @Test("Les noms invalides sont refusés", arguments: ["", "  ", ".", "..", "a/b", "a:b"])
    func invalidNames(name: String) {
        #expect(throws: FileSystemError.invalidName) { try FileSystemService.validated(name) }
    }
}
