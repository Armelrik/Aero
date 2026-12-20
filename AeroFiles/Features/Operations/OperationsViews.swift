import SwiftUI
import AeroKit

/// Bouton de barre d'outils : anneau de progression visible pendant les opérations (§3).
struct OperationsToolbarButton: View {
    @Environment(OperationCenter.self) private var operations
    @State private var showSheet = false

    var body: some View {
        Button { showSheet = true } label: {
            if operations.hasActive {
                ZStack {
                    Circle().stroke(.white.opacity(0.2), lineWidth: 3)
                    Circle().trim(from: 0, to: operations.overallProgress)
                        .stroke(Aero.lime, style: StrokeStyle(lineWidth: 3, lineCap: .round))
                        .rotationEffect(.degrees(-90))
                    Text("\(operations.activeRecords.count)").font(.caption2.bold())
                }
                .frame(width: 24, height: 24)
            } else {
                Image(systemName: "list.bullet.rectangle")
            }
        }
        .accessibilityLabel(operations.hasActive ? "\(operations.activeRecords.count) opération(s) en cours" : "Journal des opérations")
        .sheet(isPresented: $showSheet) { OperationsSheet() }
    }
}

/// File d'attente et journal des opérations récentes.
struct OperationsSheet: View {
    @Environment(OperationCenter.self) private var operations
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                if operations.records.isEmpty {
                    ContentUnavailableView("Aucune opération", systemImage: "tray",
                                           description: Text("Les copies, déplacements et suppressions apparaîtront ici."))
                }
                ForEach(operations.records) { record in
                    OperationRow(record: record)
                }
            }
            .navigationTitle("Opérations")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Effacer terminées") { operations.clearFinished() }
                        .disabled(operations.records.allSatisfy { !$0.state.isFinished })
                }
                ToolbarItem(placement: .confirmationAction) { Button("OK") { dismiss() } }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

private struct OperationRow: View {
    @Environment(OperationCenter.self) private var operations
    let record: OperationRecord

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Image(systemName: record.request.kind.systemImage).foregroundStyle(Aero.emerald)
                Text(record.request.summary).font(.subheadline).lineLimit(2)
                Spacer()
                if !record.state.isFinished {
                    Button("Annuler", systemImage: "xmark.circle.fill") { operations.cancel(record) }
                        .labelStyle(.iconOnly)
                        .foregroundStyle(.secondary)
                }
            }
            stateView
            if let failures = record.report?.failures, !failures.isEmpty {
                ForEach(failures, id: \.self) { failure in
                    Label("\(failure.itemName) : \(failure.message)", systemImage: "exclamationmark.triangle.fill")
                        .font(.caption).foregroundStyle(.orange)
                }
            }
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
    }

    @ViewBuilder
    private var stateView: some View {
        switch record.state {
        case .pending:
            Label("En attente", systemImage: "clock").font(.caption).foregroundStyle(.secondary)
        case .running(let progress):
            ProgressView(value: progress.fraction) {
                Text(progress.currentItemName ?? "Préparation…").font(.caption)
            } currentValueLabel: {
                Text("\(progress.completedItems)/\(progress.totalItems) • \(ByteFormatting.string(progress.completedBytes)) / \(ByteFormatting.string(progress.totalBytes))")
                    .font(.caption2.monospacedDigit())
            }
            .tint(Aero.lime)
        case .waitingForConflict:
            Label("En attente de votre décision (conflit de nom)", systemImage: "questionmark.circle")
                .font(.caption).foregroundStyle(.yellow)
        case .completed(let succeeded, let skipped):
            Label(skipped > 0 ? "Terminée • \(succeeded) réussi(s), \(skipped) ignoré(s)" : "Terminée • \(succeeded) élément(s)",
                  systemImage: "checkmark.circle.fill")
                .font(.caption).foregroundStyle(Aero.lime)
        case .failed(let message):
            Label(message, systemImage: "xmark.octagon.fill").font(.caption).foregroundStyle(.red)
        case .cancelled:
            Label("Annulée", systemImage: "stop.circle").font(.caption).foregroundStyle(.secondary)
        }
    }
}

/// Gestion des conflits : remplacer, conserver les deux, ignorer (§4).
struct ConflictSheet: View {
    @Environment(OperationCenter.self) private var operations
    let pending: PendingConflict
    @State private var applyToAll = false

    var body: some View {
        VStack(spacing: 18) {
            Image(systemName: "doc.on.doc.fill").font(.system(size: 40)).foregroundStyle(Aero.primaryGradient)
            Text("« \(pending.conflict.existing.lastPathComponent) » existe déjà")
                .font(.headline).multilineTextAlignment(.center)
            Text("dans « \(pending.conflict.existing.deletingLastPathComponent().lastPathComponent) ». Que voulez-vous faire ?")
                .font(.subheadline).foregroundStyle(.secondary).multilineTextAlignment(.center)

            Toggle("Appliquer aux conflits suivants", isOn: $applyToAll)

            GlassEffectContainer(spacing: 10) {
                VStack(spacing: 10) {
                    choice(.keepBoth, prominent: true)
                    choice(.replace)
                    choice(.skip)
                }
            }
        }
        .padding(24)
    }

    private func choice(_ resolution: ConflictResolution, prominent: Bool = false) -> some View {
        Button {
            operations.resolve(resolution, applyToAll: applyToAll)
        } label: {
            Text(resolution.title).frame(maxWidth: .infinity, minHeight: 36)
        }
        .buttonStyle(.glass)
        .tint(prominent ? Aero.emerald : nil)
    }
}
