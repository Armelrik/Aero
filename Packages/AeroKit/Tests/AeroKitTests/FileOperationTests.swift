import Foundation
import Testing
@testable import AeroKit

@Suite("Moteur d'opérations")
struct FileOperationTests {
    @Test func copyKeepsBothOnConflict() async throws {
        let tmp = try TemporaryDirectory()
        let source = try tmp.file("A/Budget.xlsx", contents: "nouveau")
        try tmp.file("B/Budget.xlsx", contents: "ancien")
        let destination = tmp.url.appendingPathComponent("B")

        let report = await FileOperationEngine().perform(
            FileOperationRequest(kind: .copy, sources: [source], destination: destination,
                                 conflictPolicy: .always(.keepBoth))
        )
        #expect(report.failures.isEmpty)
        #expect(report.succeeded.map(\.lastPathComponent) == ["Budget 2.xlsx"])
        #expect(FileManager.default.fileExists(atPath: source.path))
    }

    @Test func moveReplacesWhenAsked() async throws {
        let tmp = try TemporaryDirectory()
        let source = try tmp.file("A/Plan.txt", contents: "v2")
        let existing = try tmp.file("B/Plan.txt", contents: "v1")

        let report = await FileOperationEngine().perform(
            FileOperationRequest(kind: .move, sources: [source], destination: existing.deletingLastPathComponent()),
            resolveConflict: { _ in .replace }
        )
        #expect(report.succeeded.count == 1)
        #expect(!FileManager.default.fileExists(atPath: source.path))
        #expect(try String(contentsOf: existing, encoding: .utf8) == "v2")
    }

    @Test func skipLeavesDestinationUntouched() async throws {
        let tmp = try TemporaryDirectory()
        let source = try tmp.file("A/x.txt", contents: "new")
        let existing = try tmp.file("B/x.txt", contents: "old")
        let report = await FileOperationEngine().perform(
            FileOperationRequest(kind: .copy, sources: [source], destination: existing.deletingLastPathComponent(),
                                 conflictPolicy: .always(.skip))
        )
        #expect(report.skipped.count == 1)
        #expect(try String(contentsOf: existing, encoding: .utf8) == "old")
    }

    @Test func refusesCopyIntoOwnSubfolder() async throws {
        let tmp = try TemporaryDirectory()
        let folder = try tmp.folder("Projets")
        let child = try tmp.folder("Projets/Archive")
        let report = await FileOperationEngine().perform(
            FileOperationRequest(kind: .copy, sources: [folder], destination: child)
        )
        #expect(report.failures.count == 1)
    }

    @Test func duplicateAndDelete() async throws {
        let tmp = try TemporaryDirectory()
        let file = try tmp.file("Note.md")
        let engine = FileOperationEngine()
        let dup = await engine.perform(FileOperationRequest(kind: .duplicate, sources: [file]))
        #expect(dup.succeeded.first?.lastPathComponent == "Note copie.md")

        let del = await engine.perform(FileOperationRequest(kind: .delete, sources: [file]))
        #expect(del.succeeded.count == 1)
        #expect(!FileManager.default.fileExists(atPath: file.path))
    }

    @Test func progressReachesCompletion() async throws {
        let tmp = try TemporaryDirectory()
        let files = try (1...3).map { try tmp.file("src/f\($0).txt", contents: String(repeating: "a", count: 100)) }
        let dest = try tmp.folder("dst")

        actor Recorder { var last: OperationProgress?; func set(_ p: OperationProgress) { last = p } }
        let recorder = Recorder()
        _ = await FileOperationEngine().perform(
            FileOperationRequest(kind: .copy, sources: files, destination: dest),
            onProgress: { await recorder.set($0) }
        )
        let last = await recorder.last
        #expect(last?.completedItems == 3)
        #expect(last?.fraction == 1)
    }
}

@Suite("Analyse du stockage")
struct StorageTests {
    @Test func scanAggregatesByCategory() async throws {
        let tmp = try TemporaryDirectory()
        try tmp.file("Docs/a.pdf", contents: String(repeating: "p", count: 1_000))
        try tmp.file("Docs/b.pdf", contents: "p")
        try tmp.file("Photos/c.jpg", contents: String(repeating: "j", count: 5_000))
        try tmp.file(".cache/hidden.bin", contents: "h")

        let report = await StorageScanner().scan(roots: [tmp.url])
        #expect(report.fileCount == 3)
        #expect(report.categories[.documents]?.fileCount == 2)
        #expect(report.largestFiles.first?.name == "c.jpg")
    }

    @Test func findsExactDuplicatesOnly() async throws {
        let tmp = try TemporaryDirectory()
        try tmp.file("1/photo.jpg", contents: "identique")
        try tmp.file("2/photo copie.jpg", contents: "identique")
        try tmp.file("3/autre.jpg", contents: "different")   // même taille, contenu différent

        let report = await StorageScanner().scan(roots: [tmp.url])
        let groups = await DuplicateFinder().findDuplicates(in: report.allFiles)
        #expect(groups.count == 1)
        #expect(groups.first?.files.count == 2)
        #expect(groups.first?.reclaimableBytes == 9)
    }
}
