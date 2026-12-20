import Foundation

/// Historique de navigation d'un panneau/onglet : retour, avance, fil d'Ariane (§3, §4).
public struct NavigationHistory: Hashable, Codable, Sendable {
    /// Racine de l'emplacement (ne peut pas être dépassée en remontant).
    public private(set) var root: URL
    public private(set) var current: URL
    public private(set) var backStack: [URL] = []
    public private(set) var forwardStack: [URL] = []

    public init(root: URL) {
        self.root = root.standardizedFileURL
        self.current = self.root
    }

    public var canGoBack: Bool { !backStack.isEmpty }
    public var canGoForward: Bool { !forwardStack.isEmpty }
    public var canGoUp: Bool { current.standardizedFileURL.path != root.path }

    /// Ouvre un dossier ; vide l'historique « avance ».
    public mutating func navigate(to url: URL) {
        let target = url.standardizedFileURL
        guard target != current else { return }
        backStack.append(current)
        forwardStack.removeAll()
        current = target
    }

    public mutating func goBack() {
        guard let previous = backStack.popLast() else { return }
        forwardStack.append(current)
        current = previous
    }

    public mutating func goForward() {
        guard let next = forwardStack.popLast() else { return }
        backStack.append(current)
        current = next
    }

    public mutating func goUp() {
        guard canGoUp else { return }
        navigate(to: current.deletingLastPathComponent())
    }

    /// Change d'emplacement racine (ex. iCloud Drive -> dossier local).
    public mutating func reset(root newRoot: URL) {
        root = newRoot.standardizedFileURL
        current = root
        backStack.removeAll()
        forwardStack.removeAll()
    }

    /// Segments cliquables du fil d'Ariane, de la racine au dossier courant.
    public func breadcrumb(rootTitle: String) -> [BreadcrumbSegment] {
        var segments = [BreadcrumbSegment(title: rootTitle, url: root)]
        let rootComponents = root.pathComponents
        let currentComponents = current.pathComponents
        guard currentComponents.count > rootComponents.count,
              Array(currentComponents.prefix(rootComponents.count)) == rootComponents else {
            return segments
        }
        var url = root
        for component in currentComponents.dropFirst(rootComponents.count) {
            url.appendPathComponent(component, isDirectory: true)
            segments.append(BreadcrumbSegment(title: component, url: url))
        }
        return segments
    }
}

public struct BreadcrumbSegment: Hashable, Sendable, Identifiable {
    public var id: URL { url }
    public let title: String
    public let url: URL
}
