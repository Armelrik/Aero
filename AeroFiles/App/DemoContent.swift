#if DEBUG
import Foundation

/// Contenu de démonstration (builds DEBUG uniquement) pour tester l'explorateur au simulateur.
enum DemoContent {
    static func seedIfNeeded(in documents: URL) {
        let marker = documents.appendingPathComponent(".aero-demo-seeded")
        guard !FileManager.default.fileExists(atPath: marker.path) else { return }
        let files: [String: Int] = [
            "Travail/Cahier_des_charges.pdf": 420_000,
            "Travail/Budget.xlsx": 110_000,
            "Travail/Planning.docx": 34_000,
            "Projets/Roadmap.xlsx": 110_000,
            "Projets/Architecture.json": 8_000,
            "Projets/Présentation.pptx": 1_260_000,
            "Personnel/Photo vacances.jpg": 2_400_000,
            "Personnel/Photo vacances (copie).jpg": 2_400_000,
            "Téléchargements/Installation.zip": 4_260_000,
            "Téléchargements/Demo.mp4": 12_800_000,
            "Téléchargements/Podcast.m4a": 3_100_000,
            "Notes.txt": 1_200,
        ]
        for (path, size) in files {
            let url = documents.appendingPathComponent(path)
            try? FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
            // Les deux photos partagent le même contenu pour illustrer la détection de doublons.
            let byte: UInt8 = path.contains("Photo vacances") ? 0x2A : UInt8(truncatingIfNeeded: path.hashValue)
            try? Data(repeating: byte, count: size).write(to: url)
        }
        FileManager.default.createFile(atPath: marker.path, contents: nil)
    }
}
#endif
