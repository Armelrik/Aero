import Foundation

/// Type d'opération gérée par la file (§4 « Gestionnaire d'opérations »).
public enum FileOperationKind: String, Codable, Sendable {
    case copy, move, delete, duplicate, compress, extract

    public var title: String {
        switch self {
        case .copy: "Copie"
        case .move: "Déplacement"
        case .delete: "Suppression"
        case .duplicate: "Duplication"
        case .compress: "Compression"
        case .extract: "Extraction"
        }
    }

    public var systemImage: String {
        switch self {
        case .copy: "doc.on.doc"
        case .move: "folder.badge.gearshape"
        case .delete: "trash"
        case .duplicate: "plus.square.on.square"
        case .compress: "archivebox"
        case .extract: "archivebox.fill"
        }
    }
}

/// Résolution d'un conflit de nom à la destination.
public enum ConflictResolution: String, Codable, Sendable, CaseIterable {
    case replace, keepBoth, skip

    public var title: String {
        switch self {
        case .replace: "Remplacer"
        case .keepBoth: "Conserver les deux"
        case .skip: "Ignorer"
        }
    }
}

/// Politique appliquée aux conflits d'une opération.
public enum ConflictPolicy: Sendable, Equatable {
    /// Demander à l'utilisateur pour chaque conflit (« examiner »).
    case ask
    /// Appliquer la même résolution à tous les conflits.
    case always(ConflictResolution)
}

public struct FileOperationRequest: Sendable, Identifiable {
    public let id: UUID
    public let kind: FileOperationKind
    public let sources: [URL]
    /// Dossier de destination (copy/move/compress/extract). Ignoré pour delete/duplicate.
    public let destination: URL?
    public let conflictPolicy: ConflictPolicy

    public init(
        id: UUID = UUID(),
        kind: FileOperationKind,
        sources: [URL],
        destination: URL? = nil,
        conflictPolicy: ConflictPolicy = .ask
    ) {
        self.id = id
        self.kind = kind
        self.sources = sources
        self.destination = destination
        self.conflictPolicy = conflictPolicy
    }

    public var summary: String {
        let count = sources.count
        let what = count == 1 ? "« \(sources[0].lastPathComponent) »" : "\(count) éléments"
        if let destination, [.copy, .move, .extract].contains(kind) {
            return "\(kind.title) de \(what) vers « \(destination.lastPathComponent) »"
        }
        return "\(kind.title) de \(what)"
    }
}

/// Conflit présenté à l'utilisateur quand la politique est `.ask`.
public struct FileConflict: Sendable, Identifiable {
    public var id: URL { existing }
    public let source: URL
    public let existing: URL
}

public struct OperationProgress: Sendable, Equatable {
    public var completedBytes: Int64
    public var totalBytes: Int64
    public var completedItems: Int
    public var totalItems: Int
    public var currentItemName: String?

    public init(completedBytes: Int64 = 0, totalBytes: Int64 = 0, completedItems: Int = 0,
                totalItems: Int = 0, currentItemName: String? = nil) {
        self.completedBytes = completedBytes
        self.totalBytes = totalBytes
        self.completedItems = completedItems
        self.totalItems = totalItems
        self.currentItemName = currentItemName
    }

    public var fraction: Double {
        if totalBytes > 0 { return min(1, Double(completedBytes) / Double(totalBytes)) }
        return totalItems > 0 ? Double(completedItems) / Double(totalItems) : 0
    }
}

public struct OperationFailure: Sendable, Hashable {
    public let itemName: String
    public let message: String
}

public struct OperationReport: Sendable {
    public var succeeded: [URL] = []
    public var skipped: [URL] = []
    public var failures: [OperationFailure] = []
    public var wasCancelled = false

    public var hasErrors: Bool { !failures.isEmpty }
}

/// États affichés dans la file : en attente, en cours, terminée, en erreur, annulée.
public enum OperationState: Sendable, Equatable {
    case pending
    case running(OperationProgress)
    case waitingForConflict
    case completed(succeeded: Int, skipped: Int)
    case failed(String)
    case cancelled

    public var isFinished: Bool {
        switch self {
        case .completed, .failed, .cancelled: true
        default: false
        }
    }
}
