import Foundation

/// Entrée de l'historique AERO (AERO Timeline) : uniquement les opérations faites dans AERO (§9).
public struct OperationLogEntry: Identifiable, Codable, Hashable, Sendable {
    public enum Origin: String, Codable, Sendable {
        case user, cleaning
    }

    public let id: UUID
    public let date: Date
    public let kind: FileOperationKind
    public let origin: Origin
    public let summary: String
    public let succeeded: Int
    public let skipped: Int
    public let failed: Int
    /// Octets concernés (libérés pour un nettoyage).
    public let bytes: Int64

    public init(id: UUID = UUID(), date: Date = Date(), kind: FileOperationKind, origin: Origin = .user,
                summary: String, succeeded: Int, skipped: Int = 0, failed: Int = 0, bytes: Int64 = 0) {
        self.id = id
        self.date = date
        self.kind = kind
        self.origin = origin
        self.summary = summary
        self.succeeded = succeeded
        self.skipped = skipped
        self.failed = failed
        self.bytes = bytes
    }
}

/// Historique persistant en JSON (Application Support), borné en taille.
public actor OperationLogStore {
    public let fileURL: URL
    public let capacity: Int
    private var entries: [OperationLogEntry]?

    public init(fileURL: URL, capacity: Int = 500) {
        self.fileURL = fileURL
        self.capacity = capacity
    }

    /// Emplacement par défaut : Application Support/AeroFiles/history.json (non visible dans Fichiers).
    public static func defaultFileURL() -> URL {
        let support = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        return support.appendingPathComponent("AeroFiles/history.json")
    }

    /// Entrées, de la plus récente à la plus ancienne.
    public func all() -> [OperationLogEntry] {
        if let entries { return entries }
        let loaded = (try? Data(contentsOf: fileURL))
            .flatMap { try? Self.decoder.decode([OperationLogEntry].self, from: $0) } ?? []
        entries = loaded
        return loaded
    }

    public func append(_ entry: OperationLogEntry) throws {
        var current = all()
        current.insert(entry, at: 0)
        if current.count > capacity { current.removeLast(current.count - capacity) }
        entries = current
        try save(current)
    }

    public func clear() throws {
        entries = []
        try save([])
    }

    /// Espace total libéré par les nettoyages.
    public func totalFreedBytes() -> Int64 {
        all().filter { $0.origin == .cleaning }.reduce(0) { $0 + $1.bytes }
    }

    private func save(_ entries: [OperationLogEntry]) throws {
        try FileManager.default.createDirectory(at: fileURL.deletingLastPathComponent(), withIntermediateDirectories: true)
        try Self.encoder.encode(entries).write(to: fileURL, options: .atomic)
    }

    private static let encoder: JSONEncoder = {
        let encoder = JSONEncoder()
        encoder.dateEncodingStrategy = .iso8601
        return encoder
    }()

    private static let decoder: JSONDecoder = {
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .iso8601
        return decoder
    }()
}
