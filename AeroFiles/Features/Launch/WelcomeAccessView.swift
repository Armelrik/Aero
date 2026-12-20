import SwiftUI

/// Premier lancement : propose d'autoriser l'accès à « Sur mon iPhone ».
/// iOS interdit d'ajouter un dossier sans l'accord explicite de l'utilisateur :
/// on ouvre donc directement le sélecteur, à l'utilisateur de valider.
struct WelcomeAccessView: View {
    @Environment(AppModel.self) private var model
    var onDone: () -> Void

    private var deviceName: String {
        UIDevice.current.userInterfaceIdiom == .pad ? "iPad" : "iPhone"
    }

    var body: some View {
        ZStack {
            AeroBackground()
            ScrollView {
                VStack(alignment: .leading, spacing: 22) {
                    Image(systemName: "folder.badge.plus")
                        .font(.system(size: 54))
                        .foregroundStyle(Aero.lime)
                        .frame(maxWidth: .infinity)
                        .padding(.top, 40)

                    Text("Accédez aux fichiers de votre \(deviceName)")
                        .font(.title2.bold())
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .multilineTextAlignment(.center)

                    Text("Pour protéger vos données, iOS demande votre accord avant qu'une app ouvre un dossier. Faites-le une seule fois : AERO Files s'en souviendra.")
                        .foregroundStyle(.white.opacity(0.8))
                        .multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity)

                    VStack(alignment: .leading, spacing: 14) {
                        step(1, "Touchez « Autoriser l'accès » ci-dessous.")
                        step(2, "Dans le sélecteur, touchez « Parcourir », puis « Sur mon \(deviceName) ».")
                        step(3, "Touchez « Ouvrir » en haut à droite.")
                    }
                    .padding(18)
                    .aeroGlass(cornerRadius: 22)

                    Text("Astuce : vous pourrez ajouter d'autres dossiers (Téléchargements, iCloud Drive, clé USB…) depuis l'Accueil, section Emplacements.")
                        .font(.footnote)
                        .foregroundStyle(.white.opacity(0.65))

                    VStack(spacing: 12) {
                        Button {
                            onDone()
                            model.showFolderPicker = true
                        } label: {
                            Label("Autoriser l'accès", systemImage: "checkmark.shield")
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 6)
                        }
                        .buttonStyle(.glassProminent)

                        Button("Plus tard") { onDone() }
                            .buttonStyle(.glass)
                    }
                    .padding(.top, 6)
                }
                .padding(24)
                .frame(maxWidth: 560)
                .frame(maxWidth: .infinity)
            }
        }
    }

    private func step(_ number: Int, _ text: String) -> some View {
        HStack(alignment: .top, spacing: 12) {
            Text("\(number)")
                .font(.headline)
                .frame(width: 28, height: 28)
                .background(Circle().fill(Aero.emerald))
                .foregroundStyle(.white)
            Text(text)
                .foregroundStyle(.white)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}
