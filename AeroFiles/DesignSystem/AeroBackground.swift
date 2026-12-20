import SwiftUI

/// Fond « aurore » Aero : maillage de dégradés vert/turquoise + traînée lumineuse.
/// L'animation est coupée si « Réduire les animations » est actif.
struct AeroBackground: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 20, paused: reduceMotion)) { context in
            let t = reduceMotion ? 0 : context.date.timeIntervalSinceReferenceDate
            let drift = Float(sin(t / 6) * 0.08)

            MeshGradient(
                width: 3, height: 3,
                points: [
                    [0, 0], [0.5, 0], [1, 0],
                    [0, 0.5], [0.5 + drift, 0.45 - drift], [1, 0.55],
                    [0, 1], [0.5, 1], [1, 1]
                ],
                colors: [
                    Aero.abyss, Aero.forest, Aero.emerald.opacity(0.9),
                    Aero.forest, Aero.turquoise.opacity(0.55), Aero.abyss,
                    Aero.abyss, Aero.emerald.opacity(0.7), Aero.lime.opacity(0.6)
                ]
            )
            .overlay {
                // Traînée lumineuse diagonale, signature visuelle Aero.
                Capsule()
                    .fill(LinearGradient(
                        colors: [.clear, Aero.lime.opacity(0.35), Aero.glacier.opacity(0.25), .clear],
                        startPoint: .leading, endPoint: .trailing
                    ))
                    .frame(height: 90)
                    .blur(radius: 30)
                    .rotationEffect(.degrees(-28 + sin(t / 8) * 4))
                    .offset(y: 120)
            }
        }
        .ignoresSafeArea()
        .accessibilityHidden(true)
    }
}

#Preview { AeroBackground() }
