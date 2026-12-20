import SwiftUI
import PDFKit
import AeroKit

/// Contrôleur partagé entre SwiftUI et la PDFView UIKit.
@MainActor
@Observable
final class PDFReaderController {
    let url: URL
    let document: PDFDocument?
    var currentPageIndex = 0
    var searchResults: [PDFSelection] = []
    var searchIndex = 0
    var hasUnsavedChanges = false
    @ObservationIgnored weak var pdfView: PDFView?

    init(url: URL) {
        self.url = url
        self.document = PDFDocument(url: url)
    }

    var pageCount: Int { document?.pageCount ?? 0 }

    func go(to index: Int) {
        guard let page = document?.page(at: index) else { return }
        pdfView?.go(to: page)
    }

    func search(_ query: String) {
        guard let document, !query.isEmpty else {
            searchResults = []
            pdfView?.highlightedSelections = nil
            return
        }
        searchResults = document.findString(query, withOptions: [.caseInsensitive, .diacriticInsensitive])
        searchResults.forEach { $0.color = UIColor(Aero.lime).withAlphaComponent(0.5) }
        pdfView?.highlightedSelections = searchResults
        searchIndex = 0
        showCurrentResult()
    }

    func nextResult() {
        guard !searchResults.isEmpty else { return }
        searchIndex = (searchIndex + 1) % searchResults.count
        showCurrentResult()
    }

    private func showCurrentResult() {
        guard searchResults.indices.contains(searchIndex) else { return }
        let selection = searchResults[searchIndex]
        pdfView?.setCurrentSelection(selection, animate: true)
        pdfView?.go(to: selection)
    }

    /// Surligne le texte sélectionné (annotation PDF standard, lisible par les autres lecteurs).
    func highlightSelection() {
        guard let selection = pdfView?.currentSelection else { return }
        for line in selection.selectionsByLine() {
            guard let page = line.pages.first else { continue }
            let annotation = PDFAnnotation(bounds: line.bounds(for: page), forType: .highlight, withProperties: nil)
            annotation.color = UIColor.systemYellow.withAlphaComponent(0.55)
            page.addAnnotation(annotation)
        }
        pdfView?.clearSelection()
        hasUnsavedChanges = true
    }

    func save() -> Bool {
        guard let document, document.write(to: url) else { return false }
        hasUnsavedChanges = false
        return true
    }
}

/// Lecteur PDF : navigation par pages, miniatures, recherche, surlignage, extraction (§7).
struct PDFReaderView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(AppModel.self) private var model
    @State private var controller: PDFReaderController
    @State private var query = ""
    @State private var showThumbnails = true
    @State private var showExtract = false
    @State private var confirmClose = false

    init(url: URL) {
        _controller = State(initialValue: PDFReaderController(url: url))
    }

    var body: some View {
        NavigationStack {
            Group {
                if controller.document == nil {
                    ContentUnavailableView("PDF illisible", systemImage: "doc.questionmark",
                                           description: Text("Ce document est protégé ou endommagé."))
                } else {
                    VStack(spacing: 0) {
                        PDFKitView(controller: controller)
                        if showThumbnails {
                            PDFThumbnailStrip(controller: controller)
                                .frame(height: 84)
                                .background(.ultraThinMaterial)
                        }
                    }
                }
            }
            .navigationTitle(controller.url.lastPathComponent)
            .navigationBarTitleDisplayMode(.inline)
            .searchable(text: $query, placement: .toolbar, prompt: "Rechercher dans le PDF")
            .onSubmit(of: .search) { controller.search(query) }
            .onChange(of: query) { if query.isEmpty { controller.search("") } }
            .toolbar { toolbar }
            .safeAreaInset(edge: .top) {
                if !controller.searchResults.isEmpty {
                    HStack {
                        Text("\(controller.searchIndex + 1) / \(controller.searchResults.count) résultat(s)")
                            .font(.footnote.monospacedDigit())
                        Spacer()
                        Button("Suivant", systemImage: "chevron.down") { controller.nextResult() }
                            .buttonStyle(.glass)
                    }
                    .padding(.horizontal).padding(.vertical, 6)
                }
            }
            .sheet(isPresented: $showExtract) {
                ExtractPagesSheet(controller: controller) { range in
                    do {
                        let output = try PDFTools.extractPages(range, from: controller.url)
                        model.reloadAllPanes()
                        model.alertMessage = "Pages extraites dans « \(output.lastPathComponent) »."
                    } catch {
                        model.alertMessage = error.localizedDescription
                    }
                }
                .presentationDetents([.height(280)])
            }
            .confirmationDialog("Enregistrer les surlignages ?", isPresented: $confirmClose, titleVisibility: .visible) {
                Button("Enregistrer") { _ = controller.save(); dismiss() }
                Button("Ignorer les modifications", role: .destructive) { dismiss() }
            }
        }
    }

    @ToolbarContentBuilder
    private var toolbar: some ToolbarContent {
        ToolbarItem(placement: .cancellationAction) {
            Button("Fermer") {
                if controller.hasUnsavedChanges { confirmClose = true } else { dismiss() }
            }
        }
        ToolbarItem(placement: .principal) {
            Text("Page \(controller.currentPageIndex + 1) / \(controller.pageCount)")
                .font(.caption.monospacedDigit())
        }
        ToolbarItemGroup(placement: .primaryAction) {
            Button("Surligner", systemImage: "highlighter") { controller.highlightSelection() }
            Menu {
                Toggle("Miniatures", systemImage: "rectangle.grid.1x2", isOn: $showThumbnails)
                Button("Extraire des pages…", systemImage: "doc.on.doc") { showExtract = true }
                if controller.hasUnsavedChanges {
                    Button("Enregistrer", systemImage: "square.and.arrow.down") {
                        if !controller.save() { model.alertMessage = "Enregistrement impossible à cet emplacement." }
                    }
                }
                ShareLink(item: controller.url) { Label("Partager", systemImage: "square.and.arrow.up") }
            } label: {
                Image(systemName: "ellipsis.circle")
            }
        }
    }
}

/// Pont UIKit vers PDFView.
private struct PDFKitView: UIViewRepresentable {
    let controller: PDFReaderController

    func makeUIView(context: Context) -> PDFView {
        let view = PDFView()
        view.document = controller.document
        view.autoScales = true
        view.displayMode = .singlePageContinuous
        view.usePageViewController(false)
        view.backgroundColor = UIColor(Aero.abyss)
        controller.pdfView = view
        context.coordinator.observe(view)
        return view
    }

    func updateUIView(_ uiView: PDFView, context: Context) {}

    func makeCoordinator() -> Coordinator { Coordinator(controller: controller) }

    @MainActor
    final class Coordinator: NSObject {
        let controller: PDFReaderController
        init(controller: PDFReaderController) { self.controller = controller }

        func observe(_ view: PDFView) {
            NotificationCenter.default.addObserver(
                self, selector: #selector(pageChanged(_:)), name: .PDFViewPageChanged, object: view
            )
        }

        @objc private func pageChanged(_ notification: Notification) {
            guard let view = notification.object as? PDFView,
                  let page = view.currentPage, let document = view.document else { return }
            controller.currentPageIndex = document.index(for: page)
        }
    }
}

/// Bande de miniatures cliquables.
private struct PDFThumbnailStrip: View {
    let controller: PDFReaderController

    var body: some View {
        ScrollViewReader { proxy in
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(spacing: 8) {
                    ForEach(0..<controller.pageCount, id: \.self) { index in
                        PDFPageThumbnail(document: controller.document, index: index)
                            .frame(width: 50, height: 68)
                            .overlay(
                                RoundedRectangle(cornerRadius: 4)
                                    .strokeBorder(index == controller.currentPageIndex ? Aero.lime : .clear, lineWidth: 2)
                            )
                            .onTapGesture { controller.go(to: index) }
                            .accessibilityLabel("Page \(index + 1)")
                            .id(index)
                    }
                }
                .padding(.horizontal)
            }
            .onChange(of: controller.currentPageIndex) { _, index in
                withAnimation { proxy.scrollTo(index, anchor: .center) }
            }
        }
    }
}

private struct PDFPageThumbnail: View {
    let document: PDFDocument?
    let index: Int
    @State private var image: UIImage?

    var body: some View {
        Group {
            if let image {
                Image(uiImage: image).resizable().scaledToFit()
            } else {
                Rectangle().fill(.white.opacity(0.1))
            }
        }
        .clipShape(.rect(cornerRadius: 4))
        .task { image = document?.page(at: index)?.thumbnail(of: CGSize(width: 100, height: 136), for: .cropBox) }
    }
}

private struct ExtractPagesSheet: View {
    let controller: PDFReaderController
    var onExtract: (ClosedRange<Int>) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var from = 1
    @State private var to = 1

    var body: some View {
        NavigationStack {
            Form {
                Stepper("De la page \(from)", value: $from, in: 1...max(1, controller.pageCount))
                Stepper("À la page \(to)", value: $to, in: from...max(from, controller.pageCount))
            }
            .navigationTitle("Extraire des pages")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Annuler") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Extraire") { onExtract((from - 1)...(max(from, to) - 1)); dismiss() }
                }
            }
            .onAppear {
                from = controller.currentPageIndex + 1
                to = from
            }
        }
    }
}
