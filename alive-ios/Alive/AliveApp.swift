import SwiftUI
import UIKit
import UserNotifications

private final class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(_ application: UIApplication,
                     didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    nonisolated func userNotificationCenter(_ center: UNUserNotificationCenter,
                                             willPresent notification: UNNotification,
                                             withCompletionHandler completion: @escaping (UNNotificationPresentationOptions) -> Void) {
        completion([.banner, .sound])
    }
}

@main
@MainActor
struct AliveApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var delegate
    @StateObject private var store = AppStore()
    @Environment(\.scenePhase) private var phase

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(store)
                .environment(\.locale, store.language.locale)
                .preferredColorScheme(.dark)
                .tint(Sky.blue)
                .overlay {
                    if phase == .background {
                        Sky.night.ignoresSafeArea().overlay { Brand() }
                    }
                }
                .onChange(of: phase) { previous, current in
                    if current == .active && previous != .active {
                        Task { await store.refresh() }
                    }
                }
        }
    }
}

private struct RootView: View {
    @EnvironmentObject private var store: AppStore
    private var lang: Language { store.language }

    var body: some View {
        Group {
            if let home = store.home {
                TabView {
                    TodayView(home: home)
                        .tabItem { Label(lang.text("today"), systemImage: "moon.stars.fill") }
                    HistoryView(home: home)
                        .tabItem { Label(lang.text("history"), systemImage: "calendar") }
                    GuardianView(home: home)
                        .tabItem { Label(lang.text("guardians"), systemImage: "person.2.fill") }
                    SettingsView(home: home)
                        .tabItem { Label(lang.text("settings"), systemImage: "gearshape.fill") }
                }
                .toolbarBackground(Sky.card, for: .tabBar)
                .toolbarBackground(.visible, for: .tabBar)
            } else if store.token != nil {
                VStack(spacing: 24) {
                    Brand()
                    if store.busy {
                        ProgressView()
                    } else {
                        Button(lang.text("retry")) { Task { await store.refresh() } }
                            .buttonStyle(Primary())
                        Button(lang.text("logout")) { store.logout() }
                    }
                }
                .padding(28)
            } else {
                LoginView()
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Sky.night.ignoresSafeArea())
        .safeAreaInset(edge: .top, spacing: 0) {
            #if DEBUG
            if store.isDemo {
                Label(lang.text("demo.badge"), systemImage: "sparkles")
                    .font(.caption.bold())
                    .foregroundStyle(Sky.gold)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                    .background(Sky.card)
            }
            #endif
        }
        .safeAreaInset(edge: .top, spacing: 0) {
            if let error = store.problem {
                HStack(spacing: 12) {
                    Image(systemName: "exclamationmark.circle")
                    Text(lang.text(error)).font(.subheadline).frame(maxWidth: .infinity, alignment: .leading)
                    Button { store.problem = nil } label: {
                        Image(systemName: "xmark").padding(10)
                    }
                    .accessibilityLabel(Text(lang.text("dismiss")))
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 6)
                .foregroundStyle(Sky.gold)
                .background(Sky.card)
            }
        }
        .overlay(alignment: .topTrailing) {
            if store.busy && store.home != nil {
                ProgressView().padding(10).background(.ultraThinMaterial, in: Circle()).padding(10)
            }
        }
        .task { if store.home == nil { await store.refresh() } }
        .task(id: store.home?.today) {
            // The natural day may roll over while the app is already open.
            guard let home = store.home else { return }
            var calendar = Calendar(identifier: .gregorian)
            calendar.timeZone = home.zone
            while !Task.isCancelled {
                guard let end = calendar.dateInterval(of: .day, for: Date())?.end else { return }
                do { try await Task.sleep(for: .seconds(max(1, end.timeIntervalSinceNow + 1))) }
                catch { return }
                await store.refresh()
            }
        }
    }
}
