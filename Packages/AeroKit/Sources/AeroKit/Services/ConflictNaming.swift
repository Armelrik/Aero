import Foundation

/// Génère des noms sans collision : « Rapport 2.pdf » ou « Rapport copie.pdf ».
public enum ConflictNaming {
    public enum SuffixStyle: Sendable {
        /// « Nom 2.ext », « Nom 3.ext »… (conserver les deux)
        case number
        /// « Nom copie.ext », « Nom copie 2.ext »… (dupliquer)
        case copy
    }

    public static func uniqueURL(
        for proposed: URL,
        suffixStyle: SuffixStyle = .number,
        exists: (URL) -> Bool = { FileManager.default.fileExists(atPath: $0.path) }
    ) -> URL {
        let isCopy = suffixStyle == .copy
        if !isCopy, !exists(proposed) { return proposed }

        let directory = proposed.deletingLastPathComponent()
        let ext = proposed.pathExtension
        let base = ext.isEmpty ? proposed.lastPathComponent : proposed.deletingPathExtension().lastPathComponent

        func make(_ stem: String) -> URL {
            let fileName = ext.isEmpty ? stem : "\(stem).\(ext)"
            return directory.appendingPathComponent(fileName)
        }

        var index = isCopy ? 1 : 2
        while true {
            let stem: String
            switch suffixStyle {
            case .number: stem = "\(base) \(index)"
            case .copy: stem = index == 1 ? "\(base) copie" : "\(base) copie \(index)"
            }
            let candidate = make(stem)
            if !exists(candidate) { return candidate }
            index += 1
        }
    }
}
