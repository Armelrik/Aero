import SwiftUI
import AeroKit

/// Entrée du journal des opérations.
@MainActor
@Observable
final class OperationRecord: Identifiable {
    let id: UUID
    let request: FileOperationRequest
    let origin: OperationLogEntry.Origin
    /// Octets concernés, connus à l'avance (ex. sélection du nettoyage).
    let knownBytes: Int64
    let createdAt = Date()
    var state: OperationState = .pending
    var report: OperationReport?

    init(request: FileOperationRequest, origin: OperationLogEntry.Origin = .user, knownBytes: Int64 = 0) {
        self.id = request.id
        self.request = request
        self.origin = origin
        self.knownBytes = knownBytes
    }
}

/// Conflit en attente de décision utilisateur.
struct PendingConflict: Identifiable {
    let id = UUID()
    let operationID: UUID
    let conflict: FileConflict
    fileprivate let continuation: CheckedContinuation<ConflictResolution, Never>
}

/// File d'attente séquentielle des copies, déplacements, suppressions (§4).
@MainActor
@Observable
final class OperationCenter {
    private(set) var records: [OperationRecord] = []
    var pendingConflict: PendingConflict?
    var onOperationFinished: ((OperationRecord) -> Void)?

    private let engine = FileOperationEngine()
    private var tasks: [UUID: Task<Void, Never>] = [:]
    private var lastTask: Task<Void, Never>?
    /// Résolution « appliquer à tous » mémorisée par opération.
    private var stickyResolution: [UUID: ConflictResolution] = [:]

    var activeRecords: [OperationRecord] { records.filter { !$0.state.isFinished } }
    var hasActive: Bool { !activeRecords.isEmpty }

    /// Progression globale des opérations actives (0…1).
    var overallProgress: Double {
        let running = activeRecords.compactMap { record -> Double? in
            if case .running(let progress) = record.state { return progress.fraction }
            return 0
        }
        return running.isEmpty ? 0 : running.reduce(0, +) / Double(running.count)
    }

    func enqueue(_ request: FileOperationRequest, origin: OperationLogEntry.Origin = .user, knownBytes: Int64 = 0) {
        let record = OperationRecord(request: request, origin: origin, knownBytes: knownBytes)
        records.insert(record, at: 0)
        let previous = lastTask
        let task = Task { [weak self] in
            await previous?.value
            await self?.run(record)
        }
        tasks[record.id] = task
        lastTask = task
    }

    func cancel(_ record: OperationRecord) {
        tasks[record.id]?.cancel()
        if case .pending = record.state { record.state = .cancelled }
        if pendingConflict?.operationID == record.id { resolve(.skip, applyToAll: true) }
    }

    func clearFinished() {
        records.removeAll { $0.state.isFinished }
    }

    func resolve(_ resolution: ConflictResolution, applyToAll: Bool) {
        guard let pending = pendingConflict else { return }
        if applyToAll { stickyResolution[pending.operationID] = resolution }
        pendingConflict = nil
        pending.continuation.resume(returning: resolution)
    }

    private func run(_ record: OperationRecord) async {
        defer {
            tasks[record.id] = nil
            stickyResolution[record.id] = nil
            onOperationFinished?(record)
        }
        guard !Task.isCancelled, record.state == .pending else {
            record.state = .cancelled
            return
        }
        record.state = .running(OperationProgress(completedBytes: 0, totalBytes: 0, completedItems: 0,
                                                  totalItems: record.request.sources.count))
        let id = record.id
        let report = await engine.perform(
            record.request,
            onProgress: { [weak self] progress in
                await self?.updateProgress(id, progress)
            },
            resolveConflict: { [weak self] conflict in
                await self?.askUser(conflict, operationID: id) ?? .skip
            }
        )
        record.report = report
        if report.wasCancelled {
            record.state = .cancelled
        } else if !report.failures.isEmpty, report.succeeded.isEmpty {
            record.state = .failed(report.failures.map { "\($0.itemName) : \($0.message)" }.joined(separator: "\n"))
        } else {
            record.state = .completed(succeeded: report.succeeded.count, skipped: report.skipped.count)
        }
    }

    private func updateProgress(_ id: UUID, _ progress: OperationProgress) {
        guard let record = records.first(where: { $0.id == id }),
              !record.state.isFinished else { return }
        record.state = .running(progress)
    }

    private func askUser(_ conflict: FileConflict, operationID: UUID) async -> ConflictResolution {
        if let sticky = stickyResolution[operationID] { return sticky }
        let record = records.first { $0.id == operationID }
        let previousState = record?.state
        record?.state = .waitingForConflict
        let resolution = await withCheckedContinuation { continuation in
            pendingConflict = PendingConflict(operationID: operationID, conflict: conflict, continuation: continuation)
        }
        if let previousState { record?.state = previousState }
        return resolution
    }
}
