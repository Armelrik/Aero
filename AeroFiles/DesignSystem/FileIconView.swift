import SwiftUI
import AeroKit

/// Icône de fichier/dossier reconnaissable par type (§2 Iconographie).
struct FileIconView: View {
    let item: FileItem
    var size: CGFloat = 40

    var body: some View {
        if item.isDirectory {
            Image(systemName: "folder.fill")
                .font(.system(size: size * 0.78))
                .foregroundStyle(
                    LinearGradient(colors: [Color(red: 1, green: 0.86, blue: 0.38), Color(red: 0.96, green: 0.70, blue: 0.16)],
                                   startPoint: .top, endPoint: .bottom)
                )
                .frame(width: size, height: size)
        } else {
            let color = Aero.color(forExtension: item.fileExtension)
            ZStack(alignment: .bottom) {
                RoundedRectangle(cornerRadius: size * 0.22, style: .continuous)
                    .fill(LinearGradient(colors: [color.opacity(0.95), color.opacity(0.7)], startPoint: .top, endPoint: .bottom))
                Image(systemName: (item.category ?? .others).systemImage)
                    .font(.system(size: size * 0.42, weight: .semibold))
                    .foregroundStyle(.white)
                    .frame(maxHeight: .infinity)
                if !item.fileExtension.isEmpty, item.fileExtension.count <= 4 {
                    Text(item.fileExtension.uppercased())
                        .font(.system(size: max(7, size * 0.17), weight: .heavy))
                        .foregroundStyle(.white.opacity(0.9))
                        .padding(.bottom, size * 0.05)
                }
            }
            .frame(width: size, height: size)
        }
    }
}

/// Tuile de catégorie (Accueil / Catégories).
struct CategoryBadge: View {
    let category: FileCategory
    var size: CGFloat = 44

    var body: some View {
        Image(systemName: category.systemImage)
            .font(.system(size: size * 0.45, weight: .semibold))
            .foregroundStyle(.white)
            .frame(width: size, height: size)
            .background(
                LinearGradient(colors: [Aero.color(for: category), Aero.color(for: category).opacity(0.65)],
                               startPoint: .top, endPoint: .bottom),
                in: .rect(cornerRadius: size * 0.26, style: .continuous)
            )
            .accessibilityHidden(true)
    }
}

/// Anneau de stockage utilisé/disponible.
struct StorageRing: View {
    let fraction: Double
    var lineWidth: CGFloat = 14

    var body: some View {
        ZStack {
            Circle().stroke(.white.opacity(0.15), lineWidth: lineWidth)
            Circle()
                .trim(from: 0, to: fraction)
                .stroke(
                    AngularGradient(colors: [Aero.turquoise, Aero.emerald, Aero.lime], center: .center),
                    style: StrokeStyle(lineWidth: lineWidth, lineCap: .round)
                )
                .rotationEffect(.degrees(-90))
            VStack(spacing: 0) {
                Text(fraction, format: .percent.precision(.fractionLength(0)))
                    .font(.title2.bold())
                Text("Utilisé").font(.caption)
            }
            .foregroundStyle(.white)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Stockage utilisé")
        .accessibilityValue(Text(fraction, format: .percent.precision(.fractionLength(0))))
    }
}
