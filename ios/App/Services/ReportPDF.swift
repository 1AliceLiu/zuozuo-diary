import SwiftUI
import PDFKit
import UniformTypeIdentifiers
import ZuozuoCore

struct ExportURL: Identifiable { let id = UUID(); let url: URL }

@MainActor
enum ReportPDF {
    static func create(pet: Pet, data: DiaryData, summary: ReportSummary, month: Date, year: Date, costs: Bool, notes: Bool) throws -> URL {
        let page = CGRect(x: 0, y: 0, width: 595, height: 842)
        let renderer = UIGraphicsPDFRenderer(bounds: page)
        let bytes = renderer.pdfData { context in
            context.beginPage()
            let title = "\(pet.name) · 左左日记"
            title.draw(at: CGPoint(x: 36, y: 32), withAttributes: [.font: UIFont.boldSystemFont(ofSize: 22), .foregroundColor: UIColor(Theme.green)])
            "1AliceLiu · github.com/1AliceLiu/zuozuo-diary · 官方免费".draw(at: CGPoint(x: 36, y: 65), withAttributes: [.font: UIFont.systemFont(ofSize: 10), .foregroundColor: UIColor.secondaryLabel])
            drawChart(context: context, page: page, data: data, petID: pet.id, anchor: month, yearly: false, top: 108)
            drawChart(context: context, page: page, data: data, petID: pet.id, anchor: year, yearly: true, top: 410)
            context.beginPage()
            var y: CGFloat = 36
            let paragraph = NSMutableParagraphStyle(); paragraph.lineBreakMode = .byWordWrapping; paragraph.lineSpacing = 4
            let attributes: [NSAttributedString.Key: Any] = [.font: UIFont.systemFont(ofSize: 12), .foregroundColor: UIColor.black, .paragraphStyle: paragraph]
            for line in [title] + summary.lines(costs: costs, notes: notes) {
                // Page long notes in short pieces so a single 10,000-character field cannot overflow one page.
                let characters = Array(line)
                let pieces = stride(from: 0, to: max(1, characters.count), by: 350).map { start in String(characters[start..<min(start + 350, characters.count)]) }
                for piece in pieces {
                    let rect = (piece as NSString).boundingRect(with: CGSize(width: 523, height: .greatestFiniteMagnitude), options: [.usesLineFragmentOrigin, .usesFontLeading], attributes: attributes, context: nil)
                    let height = max(18, ceil(rect.height))
                    if y + height > 800 { context.beginPage(); y = 36 }
                    piece.draw(in: CGRect(x: 36, y: y, width: 523, height: height + 2), withAttributes: attributes)
                    y += height + 9
                }
            }
        }
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("左左日记-报告-\(UUID().uuidString.prefix(8)).pdf")
        try bytes.write(to: url, options: .atomic)
        return url
    }
    private static func drawChart(context: UIGraphicsPDFRendererContext, page: CGRect, data: DiaryData, petID: String, anchor: Date, yearly: Bool, top: CGFloat) {
        let dateTitle = yearly ? String(DiaryDate.calendar.component(.year, from: anchor)) + " 年" : String(DiaryDate.day(anchor).prefix(7))
        (dateTitle + "体重变化").draw(at: CGPoint(x: 36, y: top), withAttributes: [.font: UIFont.boldSystemFont(ofSize: 16), .foregroundColor: UIColor.black])
        let chart = WeightChart(entries: DiaryReports.weights(data: data, petID: petID, anchor: anchor, yearly: yearly), anchor: anchor, yearly: yearly)
            .padding(12).frame(width: 523, height: 225).background(.white).environment(\.colorScheme, .light).environment(\.locale, Locale(identifier: "zh_Hans_CN"))
        let image = ImageRenderer(content: chart); image.scale = 2
        image.uiImage?.draw(in: CGRect(x: 36, y: top + 30, width: 523, height: 225))
    }
}

struct ReportPreview: View {
    let url: URL
    @Environment(\.dismiss) private var dismiss
    @State private var exporting = false
    @State private var document: BinaryDocument?
    @State private var error: String?
    var body: some View {
        NavigationStack {
            PDFCanvas(url: url).navigationTitle("本期报告预览").navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) { Button("关闭") { dismiss() } }
                    ToolbarItem(placement: .confirmationAction) { Button("下载", systemImage: "square.and.arrow.down") {
                        do { document = BinaryDocument(bytes: try Data(contentsOf: url), type: .pdf); exporting = true } catch { self.error = error.localizedDescription }
                    }.accessibilityIdentifier("download-report") }
                }
                .fileExporter(isPresented: $exporting, document: document, contentType: .pdf, defaultFilename: "左左日记-报告") { result in
                    if case .failure(let problem) = result { error = problem.localizedDescription }
                }
                .alert("保存报告", isPresented: Binding(get: { error != nil }, set: { if !$0 { error = nil } })) { Button("知道了", role: .cancel) {} } message: { Text(error ?? "") }
        }
    }
}

struct PDFCanvas: UIViewRepresentable {
    let url: URL
    func makeUIView(context: Context) -> PDFView {
        let view = PDFView(); view.autoScales = true; view.displayMode = .singlePageContinuous
        view.document = PDFDocument(url: url); view.accessibilityLabel = "PDF 报告预览"
        return view
    }
    func updateUIView(_ uiView: PDFView, context: Context) {}
}

struct BinaryDocument: FileDocument {
    static let readableContentTypes: [UTType] = [.zip, .pdf]
    var bytes: Data
    var type: UTType
    init(bytes: Data, type: UTType) { self.bytes = bytes; self.type = type }
    init(configuration: ReadConfiguration) throws { bytes = configuration.file.regularFileContents ?? Data(); type = configuration.contentType }
    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper { FileWrapper(regularFileWithContents: bytes) }
}
