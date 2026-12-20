import SwiftUI

@main
struct AeroFilesApp: App {
    @State private var model = AppModel()
    @State private var store = ProStore()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(model)
                .environment(model.operations)
                .environment(model.vault)
                .environment(store)
                .preferredColorScheme(.dark)
                .tint(Aero.lime)
                .task { await model.bootstrap() }
                .task { await store.start() }
        }
    }
}
