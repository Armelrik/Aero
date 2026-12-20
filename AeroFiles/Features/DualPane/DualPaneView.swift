import SwiftUI
import AeroKit

/// Double panneau : deux emplacements indépendants + commandes de transfert (§4).
/// iPad / grande largeur : côte à côte. iPhone : panneaux empilés.
struct DualPaneView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.horizontalSizeClass) private var sizeClass
    @State private var activeSide: Side = .left

    enum Side { case left, right }

    var body: some View {
        NavigationStack {
            Group {
                if let left = model.leftPane, let right = model.rightPane {
                    VStack(spacing: 10) {
                        panes(left: left, right: right)
                        transferBar(left: left, right: right)
                    }
                    .padding(.horizontal, 10)
                    .padding(.bottom, 6)
                } else {
                    ProgressView()
                }
            }
            .aeroScreen()
            .navigationTitle("Double panneau")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) { OperationsToolbarButton() }
            }
        }
    }

    @ViewBuilder
    private func panes(left: PaneModel, right: PaneModel) -> some View {
        let layout = sizeClass == .regular
            ? AnyLayout(HStackLayout(spacing: 10))
            : AnyLayout(VStackLayout(spacing: 10))
        layout {
            pane(left, side: .left)
            pane(right, side: .right)
        }
    }

    private func pane(_ pane: PaneModel, side: Side) -> some View {
        VStack(spacing: 6) {
            locationPicker(for: pane)
            ExplorerPaneView(pane: pane, isActive: activeSide == side, showsSelectionBar: false)
        }
        .simultaneousGesture(TapGesture().onEnded { activeSide = side })
    }

    private func locationPicker(for pane: PaneModel) -> some View {
        Menu {
            ForEach(model.locations) { location in
                Button(location.name, systemImage: location.systemImage) {
                    model.switchLocation(of: pane, to: location)
                }
            }
        } label: {
            Label(pane.location.name, systemImage: pane.location.systemImage)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.white.opacity(0.8))
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.leading, 6)
    }

    private func transferBar(left: PaneModel, right: PaneModel) -> some View {
        let (source, target) = activeSide == .left ? (left, right) : (right, left)
        let arrow = sizeClass == .regular
            ? (activeSide == .left ? "arrow.right" : "arrow.left")
            : (activeSide == .left ? "arrow.down" : "arrow.up")
        let hasSelection = !source.selection.isEmpty

        return GlassEffectContainer(spacing: 10) {
            HStack(spacing: 10) {
                barButton("Copier", systemImage: "doc.on.doc", badge: arrow, enabled: hasSelection) {
                    model.transfer(from: source, to: target, move: false)
                }
                barButton("Déplacer", systemImage: "folder.badge.gearshape", badge: arrow, enabled: hasSelection) {
                    model.transfer(from: source, to: target, move: true)
                }
                barButton("Inverser", systemImage: "arrow.left.arrow.right", enabled: true) {
                    let previousLeft = model.leftPane
                    model.leftPane = model.rightPane
                    model.rightPane = previousLeft
                }
                barButton("Synchro.", systemImage: "arrow.triangle.2.circlepath", enabled: true) {
                    // Aligne le panneau cible sur l'emplacement du panneau actif.
                    target.reset(location: source.location, rootURL: source.history.root)
                    target.navigate(to: source.history.current)
                }
            }
            .padding(.horizontal, 4)
        }
        .foregroundStyle(.white)
    }

    private func barButton(_ title: String, systemImage: String, badge: String? = nil,
                           enabled: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 3) {
                HStack(spacing: 2) {
                    Image(systemName: systemImage)
                    if let badge { Image(systemName: badge).font(.caption2.bold()) }
                }
                .font(.title3)
                Text(title).font(.caption2)
            }
            .frame(maxWidth: .infinity, minHeight: 50)
        }
        .buttonStyle(.glass)
        .disabled(!enabled)
    }
}
