import SwiftUI
import AeroKit

/// AERO Timeline : historique des opérations effectuées DANS AERO (§9),
/// sans prétendre reconstituer l'historique global de l'appareil.
struct HistoryView: View {
    @Environment(AppModel.self) private var model
    @State private var confirmClear = false

    private var groups: [(day: Date, entries: [OperationLogEntry])] {
        let calendar = Calendar.current
        let grouped = Dictionary(grouping: model.history) { calendar.startOfDay(for: $0.date) }
        return grouped.keys.sorted(by: >).map { ($0, grouped[$0] ?? []) }
    }

    var body: some View {
        List {
            if model.totalFreedBytes > 0 {
                Section {
                    Label {
                        Text("\(ByteFormatting.string(model.totalFreedBytes)) libérés grâce aux nettoyages")
                    } icon: {
                        Image(systemName: "sparkles").foregroundStyle(Aero.lime)
                    }
                }
            }
            if model.history.isEmpty {
                ContentUnavailableView("Aucune opération", systemImage: "clock.arrow.circlepath",
                                       description: Text("Les copies, déplacements, compressions et nettoyages apparaîtront ici."))
            }
            ForEach(groups, id: \.day) { group in
                Section(group.day.formatted(date: .complete, time: .omitted)) {
                    ForEach(group.entries) { entry in
                        HStack(alignment: .top, spacing: 12) {
                            Image(systemName: entry.origin == .cleaning ? "sparkles" : entry.kind.systemImage)
                                .foregroundStyle(entry.failed > 0 ? .orange : Aero.emerald)
                                .frame(width: 24)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(entry.summary).font(.subheadline)
                                Text(details(entry)).font(.caption).foregroundStyle(.secondary)
                            }
                            Spacer()
                            Text(entry.date, format: .dateTime.hour().minute()).font(.caption).foregroundStyle(.secondary)
                        }
                        .accessibilityElement(children: .combine)
                    }
                }
            }
        }
        .navigationTitle("Historique")
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button("Effacer", role: .destructive) { confirmClear = true }.disabled(model.history.isEmpty)
            }
        }
        .confirmationDialog("Effacer l'historique ?", isPresented: $confirmClear, titleVisibility: .visible) {
            Button("Effacer l'historique", role: .destructive) { model.clearHistory() }
        } message: {
            Text("Seul le journal est effacé : aucun fichier n'est modifié.")
        }
    }

    private func details(_ entry: OperationLogEntry) -> String {
        var parts = ["\(entry.succeeded) réussi(s)"]
        if entry.skipped > 0 { parts.append("\(entry.skipped) ignoré(s)") }
        if entry.failed > 0 { parts.append("\(entry.failed) en erreur") }
        if entry.bytes > 0 { parts.append(ByteFormatting.string(entry.bytes)) }
        return parts.joined(separator: " • ")
    }
}
