import SwiftUI

enum Sky {
    static let night = Color(red: 9/255, green: 17/255, blue: 42/255)
    static let card = Color(red: 20/255, green: 31/255, blue: 61/255)
    static let blue = Color(red: 169/255, green: 212/255, blue: 1)
    static let violet = Color(red: 187/255, green: 177/255, blue: 1)
    static let gold = Color(red: 1, green: 207/255, blue: 147/255)
    static let muted = Color(red: 0.71, green: 0.77, blue: 0.89)
    static let glow = LinearGradient(colors: [blue, violet], startPoint: .leading, endPoint: .trailing)
}

struct Page<Content: View>: View {
    private let content: Content

    init(@ViewBuilder _ content: () -> Content) {
        self.content = content()
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) { content }
                .frame(maxWidth: 600, alignment: .leading)
                .padding(.horizontal, 20)
                .padding(.vertical, 18)
                .frame(maxWidth: .infinity)
        }
        .scrollDismissesKeyboard(.interactively)
        .background {
            ZStack(alignment: .top) {
                Sky.night
                LinearGradient(colors: [Sky.violet.opacity(0.1), .clear], startPoint: .top, endPoint: .bottom)
                    .frame(height: 280)
                Canvas { context, size in
                    for index in 0..<45 {
                        let x = CGFloat((index * 31 + 7) % 97) / 97 * size.width
                        let y = CGFloat((index * index + 19) % 83) / 83 * 240
                        let dot = CGRect(x: x, y: y, width: 1.6, height: 1.6)
                        context.fill(Path(ellipseIn: dot), with: .color(Sky.blue.opacity(0.36)))
                    }
                }
                .accessibilityHidden(true)
            }
            .ignoresSafeArea()
        }
    }
}

struct Primary: ButtonStyle {
    @Environment(\.isEnabled) private var enabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .multilineTextAlignment(.center)
            .frame(maxWidth: .infinity, minHeight: 54)
            .foregroundStyle(Sky.night)
            .background(Sky.glow, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
            .shadow(color: Sky.violet.opacity(0.16), radius: 16, y: 6)
            .opacity(enabled ? (configuration.isPressed ? 0.78 : 1) : 0.5)
    }
}

extension View {
    func panel() -> some View {
        padding(18)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Sky.card, in: RoundedRectangle(cornerRadius: 22, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 22, style: .continuous).stroke(.white.opacity(0.08)))
    }

    func field(_ icon: String, label: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: icon).foregroundStyle(Sky.blue).frame(width: 22).accessibilityHidden(true)
            self.accessibilityLabel(Text(label))
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 14)
        .background(Sky.card, in: RoundedRectangle(cornerRadius: 15, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 15, style: .continuous).stroke(.white.opacity(0.12)))
    }
}

struct Brand: View {
    var body: some View {
        HStack(spacing: 7) {
            Image(systemName: "sparkles").foregroundStyle(Sky.gold).accessibilityHidden(true)
            Text(verbatim: "Alive").font(.system(.title2, design: .rounded, weight: .bold))
        }
    }
}

struct Whale: View {
    let morning: Bool
    let title: String
    let subtitle: String

    var body: some View {
        Color.clear
            .frame(height: 188)
            .background {
                GeometryReader { size in
                    Image(morning ? "dawn-whale" : "night-whale")
                        .resizable().scaledToFill()
                        .frame(width: size.size.width, height: size.size.height, alignment: .trailing)
                        .accessibilityHidden(true)
                }
            }
            .overlay {
                LinearGradient(colors: [Sky.night.opacity(0.84), Sky.night.opacity(0.34), .clear],
                               startPoint: .leading, endPoint: .trailing)
            }
            .overlay(alignment: .bottomLeading) {
                VStack(alignment: .leading, spacing: 5) {
                    Text(subtitle).foregroundStyle(Sky.gold).font(.subheadline.weight(.medium))
                    Text(title).font(.system(.title, design: .rounded, weight: .bold))
                        .lineLimit(2).minimumScaleFactor(0.75)
                }
                .shadow(color: .black.opacity(0.6), radius: 5)
                .padding(18)
            }
            .clipShape(RoundedRectangle(cornerRadius: 26, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 26, style: .continuous).stroke(.white.opacity(0.13)))
    }
}

struct LanguageMenu: View {
    @EnvironmentObject private var store: AppStore

    var body: some View {
        Menu {
            ForEach(Language.allCases) { language in
                Button {
                    Task { await store.select(language) }
                } label: {
                    if store.language == language {
                        Label(language.label, systemImage: "checkmark")
                    } else {
                        Text(language.label)
                    }
                }
            }
        } label: {
            Label(store.language.label, systemImage: "globe")
                .font(.subheadline.weight(.medium))
                .foregroundStyle(Sky.blue)
                .padding(.vertical, 10)
        }
        .accessibilityLabel(Text(store.language.text("language")))
        .accessibilityValue(Text(store.language.label))
        .disabled(store.busy)
    }
}
