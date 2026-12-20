import Foundation
#if canImport(CryptoKit)
import CryptoKit
#endif

/// Statistiques d'une catégorie dans le périmètre analysé.
public struct CategoryStats: Sendable, Hashable, Identifiable {
    public var id: FileCategory { category }
    public let category: FileCategory
    public var fileCount: Int = 0
    public var totalBytes: Int64 = 0
}

/// Résultat d'une analyse. Ne décrit QUE les emplacements effectivement analysés (§6, §12).
public struct StorageReport: Sendable {
    public var scannedRoots: [URL] = []
    public var fileCount = 0
    public var totalBytes: Int64 = 0
    public var categories: [FileCategory: CategoryStats] = [:]
    public var largestFiles: [FileItem] = []
    public var oldFiles: [FileItem] = []
    public var scannedAt = Date()
    /// Tous les fichiers analysés (pour les vues Catégories).
    public var allFiles: [FileItem] = []

    public init() {}

    public var sortedCategories: [CategoryStats] {
        FileCategory.allCases.map { categories[$0] ?? CategoryStats(category: $0) }
    }

    public func files(in category: FileCategory) -> [FileItem] {
        allFiles.filter { $0.category == category }
    }

}

/// Capacité globale de l'appareil, quand iOS l'expose (valeurs approximatives).
public struct DeviceStorage: Sendable, Equatable {
    public let totalBytes: Int64
    public let availableBytes: Int64
    public var usedBytes: Int64 { max(0, totalBytes - availableBytes) }
    public var usedFraction: Double { totalBytes > 0 ? Double(usedBytes) / Double(totalBytes) : 0 }

    public init(totalBytes: Int64, availableBytes: Int64) {
        self.totalBytes = totalBytes
        self.availableBytes = availableBytes
    }

    /// Lit la capacité du volume contenant le dossier personnel de l'app.
    public static func current() -> DeviceStorage? {
        let home = URL(fileURLWithPath: NSHomeDirectory())
        #if os(iOS) || os(macOS) || os(visionOS)
        guard let values = try? home.resourceValues(forKeys: [
            .volumeTotalCapacityKey, .volumeAvailableCapacityForImportantUsageKey
        ]), let total = values.volumeTotalCapacity,
              let available = values.volumeAvailableCapacityForImportantUsage else { return nil }
        return DeviceStorage(totalBytes: Int64(total), availableBytes: available)
        #else
        guard let values = try? home.resourceValues(forKeys: [.volumeTotalCapacityKey, .volumeAvailableCapacityKey]),
              let total = values.volumeTotalCapacity, let available = values.volumeAvailableCapacity else { return nil }
        return DeviceStorage(totalBytes: Int64(total), availableBytes: Int64(available))
        #endif
    }
}

/// Parcourt récursivement les emplacements autorisés et agrège les statistiques.
public struct StorageScanner: Sendable {
    public var largestFilesLimit: Int
    public var oldFileThreshold: TimeInterval

    public init(largestFilesLimit: Int = 50, oldFileThreshold: TimeInterval = 365 * 24 * 3600) {
        self.largestFilesLimit = largestFilesLimit
        self.oldFileThreshold = oldFileThreshold
    }

    public func scan(roots: [URL], now: Date = Date()) async -> StorageReport {
        var report = StorageReport()
        report.scannedRoots = roots
        report.scannedAt = now
        for root in roots {
            guard let enumerator = FileManager.default.enumerator(
                at: root,
                includingPropertiesForKeys: FileItem.resourceKeys,
                options: [.skipsHiddenFiles, .skipsPackageDescendants]
            ) else { continue }

            while let url = enumerator.nextObject() as? URL {
                if Task.isCancelled { return report }
                guard let item = try? FileItem(url: url), !item.isDirectory else { continue }
                let size = item.size ?? 0
                let category = item.category ?? .others

                report.fileCount += 1
                report.totalBytes += size
                report.categories[category, default: CategoryStats(category: category)].fileCount += 1
                report.categories[category, default: CategoryStats(category: category)].totalBytes += size
                report.allFiles.append(item)

                if let modified = item.modificationDate, now.timeIntervalSince(modified) > oldFileThreshold {
                    report.oldFiles.append(item)
                }
            }
        }
        report.largestFiles = Array(
            report.allFiles.sorted { ($0.size ?? 0) > ($1.size ?? 0) }.prefix(largestFilesLimit)
        )
        return report
    }
}

/// Détection des doublons EXACTS par empreinte de contenu (§6).
/// Étape 1 : regroupement par taille ; étape 2 : empreinte SHA-256 des seuls candidats.
public struct DuplicateFinder: Sendable {
    public init() {}

    public struct Group: Sendable, Identifiable, Hashable {
        public var id: String { fingerprint }
        public let fingerprint: String
        public let files: [FileItem]
        /// Espace récupérable si l'on ne garde qu'un exemplaire.
        public var reclaimableBytes: Int64 { (files.first?.size ?? 0) * Int64(max(0, files.count - 1)) }
    }

    public func findDuplicates(in files: [FileItem], minimumSize: Int64 = 1) async -> [Group] {
        let bySize = Dictionary(grouping: files.filter { ($0.size ?? 0) >= minimumSize }) { $0.size ?? 0 }
        var groups: [Group] = []
        for (_, candidates) in bySize where candidates.count > 1 {
            var byHash: [String: [FileItem]] = [:]
            for file in candidates {
                if Task.isCancelled { return groups }
                guard let hash = Self.fingerprint(of: file.url) else { continue }
                byHash[hash, default: []].append(file)
            }
            for (hash, same) in byHash where same.count > 1 {
                groups.append(Group(fingerprint: hash, files: same.sorted { $0.name < $1.name }))
            }
        }
        return groups.sorted { $0.reclaimableBytes > $1.reclaimableBytes }
    }

    /// Empreinte lue par blocs de 1 Mo pour limiter la mémoire.
    static func fingerprint(of url: URL) -> String? {
        guard let handle = try? FileHandle(forReadingFrom: url) else { return nil }
        defer { try? handle.close() }
        #if canImport(CryptoKit)
        var hasher = SHA256()
        while let chunk = try? handle.read(upToCount: 1 << 20), !chunk.isEmpty {
            hasher.update(data: chunk)
        }
        return hasher.finalize().map { String(format: "%02x", $0) }.joined()
        #else
        // Repli non cryptographique (Linux, tests) : FNV-1a 64 bits.
        var hash: UInt64 = 0xcbf29ce484222325
        while let chunk = try? handle.read(upToCount: 1 << 20), !chunk.isEmpty {
            for byte in chunk { hash = (hash ^ UInt64(byte)) &* 0x100000001b3 }
        }
        return String(hash, radix: 16)
        #endif
    }
}
