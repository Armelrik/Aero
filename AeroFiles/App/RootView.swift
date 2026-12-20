import SwiftUI
import UniformTypeIdentifiers
import AeroKit

/// Navigation globale : barre d'onglets (iPhone) / barre latérale adaptable (iPad).
struct RootView: View {
    @Environment(AppModel.self) private var model
    @Environment(OperationCenter.self) private var operations
    @Environment(VaultModel.self) private var vault
    @Environment(\.scenePhase) private var scenePhase
    @State private var showSplash = true
    @AppStorage("aero.onboarding.accessAsked") private var accessAsked = false

    private var showWelcome: Bool {
        !showSplash && !accessAsked && !model.locations.contains { $0.kind == .userPicked }
    }

    var body: some View {
        @Bindable var model = model
        @Bindable var operations = operations

        ZStack {
            TabView(selection: $model.selectedTab) {
                Tab("Accueil", systemImage: "house.fill", value: AppTab.home) {
                    HomeView()
                }
                Tab("Explorer", systemImage: "folder.fill", value: AppTab.explorer) {
                    ExplorerTabsView()
                }
                Tab("Double panneau", systemImage: "rectangle.split.2x1.fill", value: AppTab.dualPane) {
                    DualPaneView()
                }
                Tab("Catégories", systemImage: "square.grid.2x2.fill", value: AppTab.categories) {
                    CategoriesView()
                }
                Tab("Nettoyage", systemImage: "sparkles", value: AppTab.cleaning) {
                    CleaningView()
                }
                Tab(value: AppTab.search, role: .search) {
                    SearchView()
                }
            }
            .tabViewStyle(.sidebarAdaptable)
            // §9 : verrouillage du Vault dès la mise en arrière-plan.
            .onChange(of: scenePhase) { _, phase in
                if phase == .background { vault.lock() }
            }
            .tabBarMinimizeBehavior(.onScrollDown)

            if showWelcome {
                WelcomeAccessView { withAnimation(.easeInOut(duration: 0.35)) { accessAsked = true } }
                    .transition(.opacity)
                    .zIndex(1)
            }
            if showSplash {
                SplashView { withAnimation(.easeInOut(duration: 0.45)) { showSplash = false } }
                    .transition(.opacity)
                    .zIndex(2)
            }
        }
        .sheet(item: $operations.pendingConflict) { pending in
            ConflictSheet(pending: pending)
                .presentationDetents([.medium])
                .interactiveDismissDisabled()
        }
        .fileImporter(isPresented: $model.showFolderPicker, allowedContentTypes: [.folder]) { result in
            switch result {
            case .success(let url): model.addPickedFolder(url)
            case .failure(let error): model.alertMessage = error.localizedDescription
            }
        }
        .alert(
            "AERO Files",
            isPresented: Binding(get: { model.alertMessage != nil }, set: { if !$0 { model.alertMessage = nil } }),
            presenting: model.alertMessage
        ) { _ in
            Button("OK", role: .cancel) {}
        } message: { message in
            Text(message)
        }
    }
}
