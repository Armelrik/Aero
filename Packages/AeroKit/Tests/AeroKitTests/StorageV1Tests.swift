import Foundation
import Testing
@testable import AeroKit

@Suite("Treemap squarifiée")
struct TreemapTests {
    @Test func areasAreProportionalAndInsideBounds() {
        let bounds = CGRect(x: 0, y: 0, width: 600, height: 400)
        let inputs = [6.0, 6, 4, 3, 2, 2, 1].enumerated().map { Treemap.Input(id: $0.offset, value: $0.element) }
        let rects = Treemap.layout(inputs, in: bounds)

        #expect(rects.count == inputs.count)
        let total = inputs.reduce(0) { $0 + $1.value }
        for input in inputs {
            let rect = try! #require(rects[input.id])
            let expected = input.value / total * Double(bounds.width * bounds.height)
            #expect(abs(Double(rect.width * rect.height) - expected) < 0.5)
            #expect(bounds.insetBy(dx: -0.01, dy: -0.01).contains(rect))
        }
        // Aucun chevauchement.
        let all = Array(rects.values)
        for i in all.indices {
            for j in all.indices where j > i {
                #expect(all[i].intersection(all[j]).width * all[i].intersection(all[j]).height < 0.01)
            }
        }
    }

    @Test func ignoresEmptyValuesAndBounds() {
        #expect(Treemap.layout([Treemap.Input(id: "a", value: 0)], in: CGRect(x: 0, y: 0, width: 10, height: 10)).isEmpty)
        #expect(Treemap.layout([Treemap.Input(id: "a", value: 5)], in: .zero).isEmpty)
    }
}

@Suite("Arborescence des tailles")
struct SizeNodeTests {
    @Test func aggregatesRecursively() throws {
        let tmp = try TemporaryDirectory()
        try tmp.file("A/1.bin", contents: String(repeating: "a", count: 300))
        try tmp.file("A/B/2.bin", contents: String(repeating: "b", count: 200))
        try tmp.file("3.bin", contents: String(repeating: "c", count: 100))
        try tmp.file(".hidden", contents: "zzzz")

        let root = SizeNode.build(at: tmp.url)
        #expect(root.size == 600)
        #expect(root.fileCount == 3)
        #expect(root.children.first?.name == "A")
        let nodeB = try #require(root.node(at: tmp.url.appendingPathComponent("A/B")))
        #expect(nodeB.size == 200)
    }
}

@Suite("Archives ZIP")
struct ArchiveTests {
    @Test func compressListAndExtractRoundTrip() throws {
        let tmp = try TemporaryDirectory()
        let folder = try tmp.folder("Projets")
        try tmp.file("Projets/plan.txt", contents: "plan")
        try tmp.file("Projets/Sous/notes.md", contents: "notes")
        let output = try tmp.folder("out")

        let archive = try ArchiveService.compress([folder], into: output)
        #expect(archive.lastPathComponent == "Projets.zip")

        let entries = try ArchiveService.entries(of: archive)
        let paths = Set(entries.filter { !$0.isDirectory }.map(\.path))
        #expect(paths == ["Projets/plan.txt", "Projets/Sous/notes.md"])

        let extracted = try ArchiveService.extract(archive, into: output)
        #expect(extracted.lastPathComponent == "Projets")
        let notes = extracted.appendingPathComponent("Projets/Sous/notes.md")
        #expect(try String(contentsOf: notes, encoding: .utf8) == "notes")

        // Seconde extraction : nouveau dossier, pas d'écrasement.
        #expect(try ArchiveService.extract(archive, into: output).lastPathComponent == "Projets 2")
    }

    @Test func multipleSourcesGoToArchiveZip() async throws {
        let tmp = try TemporaryDirectory()
        let a = try tmp.file("a.txt")
        let b = try tmp.file("b.txt")
        let report = await FileOperationEngine().perform(
            FileOperationRequest(kind: .compress, sources: [a, b], destination: tmp.url)
        )
        #expect(report.failures.isEmpty)
        #expect(report.succeeded.map(\.lastPathComponent) == ["Archive.zip"])
    }

    @Test func rejectsUnsupportedFormatsAndCorruptFiles() throws {
        let tmp = try TemporaryDirectory()
        let rar = try tmp.file("x.rar")
        #expect(throws: ArchiveError.unsupportedFormat("rar")) { try ArchiveService.entries(of: rar) }
        let broken = try tmp.file("broken.zip", contents: "pas un zip")
        #expect(throws: ArchiveError.self) { try ArchiveService.extract(broken, into: tmp.url) }
        #expect(!FileManager.default.fileExists(atPath: tmp.url.appendingPathComponent("broken").path))
    }
}

@Suite("Historique AERO")
struct OperationLogTests {
    @Test func persistsNewestFirstWithCapacity() async throws {
        let tmp = try TemporaryDirectory()
        let file = tmp.url.appendingPathComponent("history/history.json")
        let store = OperationLogStore(fileURL: file, capacity: 3)
        for index in 1...4 {
            try await store.append(OperationLogEntry(kind: .delete, origin: .cleaning, summary: "n\(index)",
                                                     succeeded: 1, bytes: Int64(index * 100)))
        }
        let reloaded = await OperationLogStore(fileURL: file).all()
        #expect(reloaded.map(\.summary) == ["n4", "n3", "n2"])
        #expect(await store.totalFreedBytes() == 900)

        try await store.clear()
        #expect(await OperationLogStore(fileURL: file).all().isEmpty)
    }
}

@Suite("Bookmarks")
struct BookmarkTests {
    @Test func roundTrip() throws {
        let tmp = try TemporaryDirectory()
        let bookmark = try LocationBookmarks.makeBookmark(for: tmp.url)
        let resolved = try LocationBookmarks.resolve(bookmark)
        #expect(resolved.url.standardizedFileURL.resolvingSymlinksInPath() == tmp.url.standardizedFileURL.resolvingSymlinksInPath())
    }
}
