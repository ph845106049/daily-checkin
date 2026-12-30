import SwiftUI

struct TodayView: View {
    @EnvironmentObject private var store: AppStore
    let home: Home
    @State private var note = ""
    @State private var sending = false
    @FocusState private var writing: Bool
    private var lang: Language { store.language }
    private var checked: Bool { home.checkedInToday }

    var body: some View {
        Page {
            HStack {
                Brand()
                Spacer()
                Text(Day.label(home.today, language: lang))
                    .foregroundStyle(Sky.muted).font(.subheadline.weight(.medium))
            }
            Whale(morning: checked, title: home.displayName, subtitle: lang.text(checked ? "thanks" : "hello"))
            if home.activeEventStatus != nil && !checked {
                Label(lang.text("activeAlert"), systemImage: "bell.badge.fill")
                    .font(.subheadline).foregroundStyle(Sky.gold)
            }
            if checked {
                VStack(spacing: 8) {
                    Label(lang.text("checked"), systemImage: "checkmark.seal.fill")
                        .font(.title3.bold()).foregroundStyle(Sky.gold)
                    if let record = home.recentCheckins.first(where: { $0.checkinDate == home.today }) {
                        Text(lang.text("recorded", record.time)).font(.subheadline).foregroundStyle(Sky.muted)
                        if let message = record.messageText, !message.isEmpty {
                            Text(message).lineLimit(3).font(.body)
                        }
                    }
                }
                .frame(maxWidth: .infinity)
                .panel()
            } else {
                VStack(alignment: .leading, spacing: 12) {
                    TextField(lang.text("note"), text: $note, axis: .vertical)
                        .lineLimit(1...5)
                        .focused($writing)
                        .field("pencil.line", label: lang.text("note"))
                        .disabled(sending)
                    if !note.isEmpty {
                        Text("\(note.utf16.count) / 500")
                            .font(.caption.monospacedDigit())
                            .foregroundStyle(note.utf16.count > 500 ? Sky.gold : Sky.muted)
                            .frame(maxWidth: .infinity, alignment: .trailing)
                    }
                    Button {
                        writing = false
                        sending = true
                        Task {
                            if await store.checkin(note.trimmed) { note = "" }
                            sending = false
                        }
                    } label: {
                        if sending { ProgressView().tint(Sky.night) }
                        else { Label(lang.text("checkin"), systemImage: "heart.fill") }
                    }
                    .buttonStyle(Primary())
                    .disabled(store.busy || sending || note.utf16.count > 500)
                    .accessibilityIdentifier("checkin")
                }
            }
            WeekStrip(home: home, lang: lang).panel()
            VStack(alignment: .leading, spacing: 14) {
                Label(lang.text("boundCount", home.guardianCount), systemImage: "person.2.fill")
                Divider()
                Label(store.reminders ? home.hourLabels : lang.text("remindersOff"),
                      systemImage: store.reminders ? "bell.fill" : "bell.slash")
            }
            .font(.subheadline)
            .foregroundStyle(Sky.muted)
            .panel()
        }
        .refreshable { await store.refresh() }
        .sensoryFeedback(.success, trigger: checked) { !$0 && $1 }
    }
}

private struct WeekStrip: View {
    let home: Home
    let lang: Language

    var body: some View {
        let days = home.lastWeek
        let done = Set(home.recentCheckins.map(\.checkinDate))
        let count = days.filter { done.contains($0) }.count
        VStack(alignment: .leading, spacing: 18) {
            HStack {
                Text(lang.text("week")).font(.headline)
                Spacer()
                Text("\(count) / 7")
                    .monospacedDigit().foregroundStyle(Sky.gold).font(.subheadline.bold())
            }
            HStack(spacing: 3) {
                ForEach(days, id: \.self) { day in
                    let completed = done.contains(day)
                    let today = day == home.today
                    VStack(spacing: 9) {
                        Text(today ? lang.text("today") : Day.label(day, language: lang, template: "EEEEE"))
                            .font(.caption.weight(.medium)).lineLimit(1).minimumScaleFactor(0.65)
                            .foregroundStyle(today ? Sky.gold : Sky.muted)
                        ZStack {
                            Circle().fill(completed ? Sky.violet : Color.white.opacity(0.05))
                            if completed {
                                Image(systemName: "checkmark").font(.caption.bold()).foregroundStyle(Sky.night)
                            } else {
                                Text(String(day.suffix(2))).font(.caption.monospacedDigit()).foregroundStyle(Sky.muted)
                            }
                        }
                        .aspectRatio(1, contentMode: .fit)
                        .frame(maxWidth: 32)
                        .overlay(Circle().inset(by: -2).stroke(today ? Sky.gold : Color.clear, lineWidth: 1.3))
                    }
                    .frame(maxWidth: .infinity)
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(Text(Day.label(day, language: lang)))
                    .accessibilityValue(Text(lang.text(completed ? "didCheck" : "noCheck")))
                }
            }
        }
    }
}

struct HistoryView: View {
    @EnvironmentObject private var store: AppStore
    let home: Home
    private var lang: Language { store.language }

    var body: some View {
        Page {
            Text(lang.text("historyTitle")).font(.largeTitle.bold())
            Text(lang.text("historyHint", home.timezone)).font(.subheadline).foregroundStyle(Sky.muted)
            if home.recentCheckins.isEmpty {
                Label(lang.text("noHistory"), systemImage: "calendar.badge.plus")
                    .foregroundStyle(Sky.muted).panel()
            }
            LazyVStack(spacing: 12) {
                ForEach(home.recentCheckins) { record in
                    VStack(alignment: .leading, spacing: 10) {
                        HStack(alignment: .firstTextBaseline) {
                            Image(systemName: "checkmark.circle.fill").foregroundStyle(Sky.violet)
                                .accessibilityHidden(true)
                            Text(Day.label(record.checkinDate, language: lang, template: "yMMMEd"))
                                .font(.headline)
                            Spacer()
                            Text(record.time).font(.subheadline.monospacedDigit()).foregroundStyle(Sky.gold)
                        }
                        if let note = record.messageText, !note.isEmpty {
                            Text(note).foregroundStyle(Sky.muted).textSelection(.enabled)
                        }
                    }
                    .panel()
                }
            }
        }
        .refreshable { await store.refresh() }
    }
}
