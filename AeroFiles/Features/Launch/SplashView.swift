import SwiftUI

/// Écran de démarrage animé : icône, nom, éditeur, version et numéro de build.
/// L'écran de lancement statique d'iOS (couleur LaunchBackground) s'affiche avant lui,
/// puis cette vue prend le relais en fondu.
struct SplashView: View {
    var onFinish: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var appeared = false
    @State private var finished = false

    var body: some View {
        ZStack {
            AeroBackground()

            VStack(spacing: 18) {
                Spacer()

                Image("SplashIcon")
                    .resizable()
                    .interpolation(.high)
                    .frame(width: 132, height: 132)
                    .clipShape(RoundedRectangle(cornerRadius: 30, style: .continuous))
                    .overlay(
                        RoundedRectangle(cornerRadius: 30, style: .continuous)
                            .strokeBorder(.white.opacity(0.35), lineWidth: 1)
                    )
                    .shadow(color: Aero.turquoise.opacity(0.55), radius: 28)
                    .scaleEffect(appeared || reduceMotion ? 1 : 0.82)
                    .accessibilityHidden(true)

                VStack(spacing: 6) {
                    Text("AERO Files")
                        .font(.system(size: 34, weight: .semibold, design: .rounded))
                        .foregroundStyle(.white)
                    Text("Gestionnaire de fichiers")
                        .font(.subheadline)
                        .foregroundStyle(.white.opacity(0.7))
                }

                Spacer()

                VStack(spacing: 4) {
                    Text("Édité par \(AppInfo.publisher)")
                        .font(.footnote.weight(.medium))
                        .foregroundStyle(.white.opacity(0.85))
                    Text(AppInfo.versionLine)
                        .font(.caption.monospacedDigit())
                        .foregroundStyle(.white.opacity(0.6))
                }
                .padding(.bottom, 28)
            }
            .opacity(appeared ? 1 : 0)
        }
        .contentShape(Rectangle())
        .onTapGesture { finish() }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
        .accessibilityHint("Touchez pour continuer")
        .task {
            withAnimation(reduceMotion ? .easeOut(duration: 0.2) : .spring(duration: 0.7, bounce: 0.25)) {
                appeared = true
            }
            try? await Task.sleep(for: .seconds(1.8))
            finish()
        }
    }

    private func finish() {
        guard !finished else { return }
        finished = true
        onFinish()
    }
}

#Preview { SplashView {} }
