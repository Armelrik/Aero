import Foundation

public enum ByteFormatting {
    /// Formate une taille en unités décimales françaises (Ko, Mo, Go).
    public static func string(_ bytes: Int64) -> String {
        bytes.formatted(.byteCount(style: .file).locale(Locale(identifier: "fr_FR")))
    }
}
