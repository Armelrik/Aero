import SwiftUI

/// Panneau vitré AERO : Liquid Glass teinté + reflet supérieur façon Vista.
/// Repli opaque si « Réduire la transparence » est activé (§2 Accessibilité).
struct AeroGlassModifier: ViewModifier {
    var cornerRadius: CGFloat
    var tint: Color
    var interactive: Bool

    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
        if reduceTransparency {
            content
                .background(Aero.forest, in: shape)
                .overlay(shape.strokeBorder(.white.opacity(0.25), lineWidth: 1))
        } else {
            content
                .glassEffect(.regular.tint(tint.opacity(0.18)).interactive(interactive), in: shape)
                .overlay {
                    // Reflet doux sur la moitié supérieure.
                    shape
                        .fill(LinearGradient(
                            colors: [.white.opacity(0.16), .white.opacity(0.02), .clear],
                            startPoint: .top, endPoint: .center
                        ))
                        .allowsHitTesting(false)
                }
        }
    }
}

extension View {
    func aeroGlass(cornerRadius: CGFloat = 22, tint: Color = Aero.emerald, interactive: Bool = false) -> some View {
        modifier(AeroGlassModifier(cornerRadius: cornerRadius, tint: tint, interactive: interactive))
    }

    /// Fond Aero plein écran + barres transparentes.
    func aeroScreen() -> some View {
        background { AeroBackground() }
            .scrollContentBackground(.hidden)
            .toolbarBackgroundVisibility(.hidden, for: .navigationBar)
    }
}

/// En-tête de section AERO.
struct AeroSectionHeader: View {
    let title: String
    var systemImage: String?

    var body: some View {
        HStack(spacing: 8) {
            if let systemImage { Image(systemName: systemImage).foregroundStyle(Aero.lime) }
            Text(title).font(.headline)
            Spacer()
        }
        .foregroundStyle(.white)
        .accessibilityAddTraits(.isHeader)
    }
}

/// Bouton principal vert citron (« Libérer 5,8 Go »).
struct AeroPrimaryButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundStyle(.white)
            .frame(maxWidth: .infinity, minHeight: 52)
            .background(Aero.primaryGradient, in: .rect(cornerRadius: 18, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .fill(LinearGradient(colors: [.white.opacity(0.35), .clear], startPoint: .top, endPoint: .center))
                    .allowsHitTesting(false)
            )
            .shadow(color: Aero.lime.opacity(0.45), radius: configuration.isPressed ? 4 : 12)
            .scaleEffect(configuration.isPressed ? 0.98 : 1)
            .animation(.snappy, value: configuration.isPressed)
    }
}

/// Panneau de CONTENU en verre dépoli (listes, grilles).
/// Apple réserve Liquid Glass à la couche de contrôles : le contenu utilise un matériau
/// teinté façon Vista, plus lisible et plus économe en rendu.
struct AeroPanelModifier: ViewModifier {
    var cornerRadius: CGFloat
    var highlighted: Bool
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
        content
            .background {
                if reduceTransparency {
                    shape.fill(Aero.forest)
                } else {
                    shape.fill(.ultraThinMaterial)
                        .overlay(shape.fill(Aero.forest.opacity(0.35)))
                        .overlay(shape.fill(LinearGradient(
                            colors: [.white.opacity(0.12), .clear], startPoint: .top, endPoint: .init(x: 0.5, y: 0.25)
                        )))
                }
            }
            .clipShape(shape)
            .overlay(
                shape.strokeBorder(
                    highlighted ? Aero.lime.opacity(0.9) : .white.opacity(0.18),
                    lineWidth: highlighted ? 2 : 1
                )
            )
    }
}

extension View {
    func aeroPanel(cornerRadius: CGFloat = 20, highlighted: Bool = false) -> some View {
        modifier(AeroPanelModifier(cornerRadius: cornerRadius, highlighted: highlighted))
    }
}
