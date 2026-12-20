import Foundation
#if canImport(CoreGraphics)
import CoreGraphics
#endif

/// Disposition « squarified » d'une treemap (Bruls, Huizing, van Wijk) :
/// des rectangles proportionnels aux tailles, aussi proches que possible du carré (§6).
public enum Treemap {
    public struct Input<ID: Hashable>: Sendable where ID: Sendable {
        public let id: ID
        public let value: Double
        public init(id: ID, value: Double) {
            self.id = id
            self.value = value
        }
    }

    /// Calcule un rectangle par élément de valeur strictement positive.
    public static func layout<ID: Hashable & Sendable>(_ items: [Input<ID>], in bounds: CGRect) -> [ID: CGRect] {
        let positive = items.filter { $0.value > 0 }.sorted { $0.value > $1.value }
        let total = positive.reduce(0) { $0 + $1.value }
        guard total > 0, bounds.width > 0, bounds.height > 0 else { return [:] }

        // Conversion des valeurs en aires.
        let scale = Double(bounds.width * bounds.height) / total
        var queue = positive.map { (id: $0.id, area: $0.value * scale) }[...]
        var remaining = bounds
        var row: [(id: ID, area: Double)] = []
        var result: [ID: CGRect] = [:]

        while let next = queue.first {
            let side = Double(min(remaining.width, remaining.height))
            if row.isEmpty || worstRatio(row + [next], side: side) <= worstRatio(row, side: side) {
                row.append(next)
                queue = queue.dropFirst()
            } else {
                remaining = place(row, in: remaining, into: &result)
                row.removeAll()
            }
        }
        if !row.isEmpty { _ = place(row, in: remaining, into: &result) }
        return result
    }

    /// Pire rapport d'aspect d'une rangée posée le long d'un côté de longueur `side`.
    static func worstRatio<ID>(_ row: [(id: ID, area: Double)], side: Double) -> Double {
        let sum = row.reduce(0) { $0 + $1.area }
        guard sum > 0, side > 0,
              let maxArea = row.map(\.area).max(), let minArea = row.map(\.area).min(), minArea > 0 else {
            return .infinity
        }
        let side2 = side * side
        return max(side2 * maxArea / (sum * sum), (sum * sum) / (side2 * minArea))
    }

    /// Pose une rangée le long du plus petit côté et renvoie l'espace restant.
    private static func place<ID>(
        _ row: [(id: ID, area: Double)], in rect: CGRect, into result: inout [ID: CGRect]
    ) -> CGRect {
        let sum = row.reduce(0) { $0 + $1.area }
        if rect.width >= rect.height {
            // Colonne verticale à gauche.
            let columnWidth = CGFloat(sum / Double(rect.height))
            var y = rect.minY
            for item in row {
                let height = CGFloat(item.area / Double(columnWidth))
                result[item.id] = CGRect(x: rect.minX, y: y, width: columnWidth, height: height)
                y += height
            }
            return CGRect(x: rect.minX + columnWidth, y: rect.minY,
                          width: max(0, rect.width - columnWidth), height: rect.height)
        } else {
            // Rangée horizontale en haut.
            let rowHeight = CGFloat(sum / Double(rect.width))
            var x = rect.minX
            for item in row {
                let width = CGFloat(item.area / Double(rowHeight))
                result[item.id] = CGRect(x: x, y: rect.minY, width: width, height: rowHeight)
                x += width
            }
            return CGRect(x: rect.minX, y: rect.minY + rowHeight,
                          width: rect.width, height: max(0, rect.height - rowHeight))
        }
    }
}
