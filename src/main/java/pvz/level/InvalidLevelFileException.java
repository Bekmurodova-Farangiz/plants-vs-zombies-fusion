package pvz.level;

/**
 * Our own CHECKED exception (it extends Exception, not RuntimeException).
 * Thrown when a level file is missing or written wrongly.
 *
 * Checked = the compiler forces every caller to either catch it or declare
 * "throws InvalidLevelFileException", so a broken level can never be ignored by mistake.
 */
public class InvalidLevelFileException extends Exception {

    private final String fileName;
    private final int lineNumber;

    public InvalidLevelFileException(String fileName, int lineNumber, String problem) {
        super(buildMessage(fileName, lineNumber, problem));
        this.fileName = fileName;
        this.lineNumber = lineNumber;
    }

    /** Exception chaining: keeps the original cause (e.g. an IOException) for debugging. */
    public InvalidLevelFileException(String fileName, int lineNumber, String problem, Throwable cause) {
        super(buildMessage(fileName, lineNumber, problem), cause);
        this.fileName = fileName;
        this.lineNumber = lineNumber;
    }

    public String getFileName() {
        return fileName;
    }

    /** 0 means "not about a specific line" (e.g. the file was not found). */
    public int getLineNumber() {
        return lineNumber;
    }

    private static String buildMessage(String fileName, int lineNumber, String problem) {
        if (lineNumber > 0) {
            return fileName + " (line " + lineNumber + "): " + problem;
        }
        return fileName + ": " + problem;
    }
}
