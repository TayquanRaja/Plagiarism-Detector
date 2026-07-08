import java.awt.HeadlessException;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.*;
import javax.swing.JFileChooser;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.Loader;
public class FileHandler {

    public static final Set<String> stopWords = new HashSet<>(Arrays.asList(
            "the", "is", "and", "of", "in", "to", "a", "an", "as", "at", "by",
            "for", "from", "on", "or", "it", "this", "that", "be", "are", "was",
            "were", "will", "has", "have", "had", "do", "does", "did", "but",
            "not", "with", "which", "you", "your", "we", "they", "them", "he",
            "she", "his", "her", "its", "our", "their"
    ));

    // ─────────────────────────────
    // LOAD SELECTED FILES (TXT + PDF)
    // ─────────────────────────────
    public Map<String, HashSet<String>> loadSelectedFiles(File[] files)
            throws FileNotFoundException, IOException {

        Map<String, HashSet<String>> documents = new HashMap<>();

        for (File file : files) {

            String name = file.getName().toLowerCase();
            HashSet<String> words;

            if (name.endsWith(".txt")) {
                words = readTxt(file);

            } else if (name.endsWith(".pdf")) {
                words = readPdf(file);

            } else {
                System.out.println("❌ Skipped: " + file.getName());
                continue;
            }

            documents.put(file.getName(), words);
            System.out.println("✔ Loaded: " + file.getName());
        }

        return documents;
    }

    // ─────────────────────────────
    // TXT FILE READER
    // ─────────────────────────────
    private HashSet<String> readTxt(File file) throws FileNotFoundException {
        return readAndProcess(new Scanner(file));
    }

    // ─────────────────────────────
    // PDF FILE READER (Apache PDFBox)
    // ─────────────────────────────
private HashSet<String> readPdf(File file) throws IOException {

    try (PDDocument document = Loader.loadPDF(file)) {

        PDFTextStripper stripper = new PDFTextStripper();
        String text = stripper.getText(document);

        return readAndProcess(new Scanner(text));
    }
}

    // ─────────────────────────────
    // CORE PROCESSING
    // ─────────────────────────────
    private HashSet<String> readAndProcess(Scanner sc) {

        HashSet<String> wordSet = new HashSet<>();

        while (sc.hasNextLine()) {

            String line = preprocessText(sc.nextLine());
            String[] words = line.split("\\s+");

            for (String word : words) {
                if (!word.isEmpty()
                        && word.length() > 2
                        && !stopWords.contains(word)) {
                    wordSet.add(word);
                }
            }
        }

        sc.close();
        return wordSet;
    }

    // ─────────────────────────────
    // TEXT CLEANING
    // ─────────────────────────────
    private String preprocessText(String text) {
        text = text.toLowerCase();
        text = text.replaceAll("#.*", " ");
        text = text.replaceAll("[^a-zA-Z]+", " ");
        return text.trim();
    }

    // ─────────────────────────────
    // FILE CHOOSER
    // ─────────────────────────────
    public File[] chooseFiles() {

        JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);

        int result = chooser.showOpenDialog(null);

        if (result == JFileChooser.APPROVE_OPTION) {
            return chooser.getSelectedFiles();
        }

        return new File[0];
    }
}